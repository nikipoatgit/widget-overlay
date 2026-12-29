package com.nikipo.widgetoverlay.overlay.editor;

import com.nikipo.widgetoverlay.media.ClockPlayer;
import com.nikipo.widgetoverlay.media.Player;
import com.nikipo.widgetoverlay.media.VideoEngine;
import com.nikipo.widgetoverlay.media.VideoInfo;
import com.nikipo.widgetoverlay.media.VideoPlayer;
import com.nikipo.widgetoverlay.overlay.WidgetLibrary;
import com.nikipo.widgetoverlay.overlay.WidgetRegistry;
import com.nikipo.widgetoverlay.overlay.editor.command.ChangePropertyCommand;
import com.nikipo.widgetoverlay.overlay.editor.command.CommandStack;
import com.nikipo.widgetoverlay.overlay.editor.command.DeleteWidgetCommand;
import com.nikipo.widgetoverlay.overlay.model.OverlayDocument;
import com.nikipo.widgetoverlay.overlay.model.UnitSystem;
import com.nikipo.widgetoverlay.overlay.model.WidgetInstance;
import com.nikipo.widgetoverlay.overlay.widget.WidgetStore;
import com.nikipo.widgetoverlay.overlay.widget.WidgetStyle;
import com.nikipo.widgetoverlay.project.Project;
import com.nikipo.widgetoverlay.settings.Settings;
import com.nikipo.widgetoverlay.telemetry.Telemetry;
import com.nikipo.widgetoverlay.ui.control.Dialogs;
import com.nikipo.widgetoverlay.ui.control.VideoStage;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.SplitPane;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;

/** The overlay page: video with widgets, playback controls, and editing panels. */
public final class OverlayEditorView extends BorderPane implements AutoCloseable {
    private final EditorState state = new EditorState(Settings.getInstance());
    private final CommandStack commands = new CommandStack();
    private final WidgetRegistry registry = new WidgetRegistry();
    private final Runnable widgetsListener;
    private final OverlayDocument document;
    private final VideoInfo videoInfo;
    private final OverlayCanvas canvas;
    private final InspectorPanel inspector;
    private final OverlayToolsPanel tools;
    private final ComboBox<UnitSystem> units = new ComboBox<>();
    private final Player player;
    private final TelemetrySynchronizer synchronizer;

    /** @param engine the project's video, or null to show the telemetry on a black background */
    public OverlayEditorView(Project project, VideoEngine engine, Runnable exportAction) {
        Telemetry telemetry = project.getTelemetry();
        document = project.getOverlay();
        videoInfo = project.getVideoInfo();
        canvas = new OverlayCanvas(document, state, registry, commands);
        inspector = new InspectorPanel(state, document, registry, commands, canvas::input, this::deleteSelected);
        VideoStage stage = createStage(engine);
        player = engine == null
                ? new ClockPlayer(telemetry.getDurationSeconds())
                : new VideoPlayer(engine, videoInfo.getStartSeconds(), videoInfo.getEndSeconds(), stage::showFrame,
                        error -> Dialogs.showError("Video playback failed", error.getMessage()));

        synchronizer = new TelemetrySynchronizer(telemetry, player, document, canvas, registry);

        VBox video = new VBox(6, new AlignmentBar(state, this::flipSelected, this::rotateSelected), stage,
                new PlaybackBar(player, videoInfo, engine != null));
        VBox.setVgrow(stage, Priority.ALWAYS);
        video.getStyleClass().add("overlay-video-column");
        tools = new OverlayToolsPanel(telemetry, document, state, registry, commands, player,
                (type, style) -> canvas.add(type, style, synchronizer.currentValue(type),
                        telemetry.isEstimated(type.capability())),
                this::delete);
        SplitPane left = new SplitPane(video, tools);
        left.setOrientation(Orientation.VERTICAL);
        left.setDividerPositions(0.72);

        SplitPane main = new SplitPane(left, createSettings(exportAction));
        main.setDividerPositions(0.73);
        setCenter(main);

        // Text fields would keep these keys for themselves.
        addEventFilter(KeyEvent.KEY_PRESSED, this::handleUndo);
        addEventHandler(KeyEvent.KEY_PRESSED, this::handleShortcut);
        synchronizer.start();
        widgetsListener = () -> Platform.runLater(this::showNewWidgets);
        WidgetLibrary.getInstance().addListener(widgetsListener);
    }

    /** Where downloaded widgets are kept. */
    public static WidgetStore widgetStore() {
        return WidgetLibrary.getInstance();
    }

    /** The ids of the styles in a project that are not installed. */
    public static List<String> missingStyles(Project project) {
        return new WidgetRegistry().missingStyles(project.getOverlay());
    }

    private void showNewWidgets() {
        registry.refresh();
        tools.refreshWidgets();
        canvas.refresh();
        inspector.refresh();
    }

    @Override
    public void close() {
        WidgetLibrary.getInstance().removeListener(widgetsListener);
        synchronizer.stop();
        player.dispose();
    }

    private VideoStage createStage(VideoEngine engine) {
        VideoStage stage = new VideoStage();
        if (engine != null) {
            stage.setMediaAspect(engine.getSourceAspect());
            stage.apply(videoInfo);
        }
        stage.getWidgetLayer().getChildren().add(canvas);
        canvas.prefWidthProperty().bind(stage.getWidgetLayer().widthProperty());
        canvas.prefHeightProperty().bind(stage.getWidgetLayer().heightProperty());
        return stage;
    }

    private Node createSettings(Runnable exportAction) {
        units.getItems().setAll(UnitSystem.values());
        units.setValue(document.getUnitSystem());
        units.valueProperty().addListener((observable, oldValue, value) -> {
            // Undo has already changed the document when it updates this control.
            if (value != document.getUnitSystem()) {
                commands.execute(new ChangePropertyCommand<>(
                        document::setUnitSystem, document.getUnitSystem(), value));
                // The usual ends of scales depend on the unit.
                inspector.refresh();
            }
        });

        VBox content = new VBox(12, header("Properties"), inspector, new Separator(),
                header("Page settings"), new Label("Unit system"), units);
        content.getStyleClass().add("overlay-settings-content");
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        VBox.setVgrow(scroll, Priority.ALWAYS);

        Button export = new Button("Export");
        export.setMaxWidth(Double.MAX_VALUE);
        // Lines up with the settings, which leave room for the scroll bar.
        VBox.setMargin(export, new Insets(0, 22, 0, 0));
        export.setOnAction(event -> exportAction.run());
        VBox column = new VBox(8, scroll, export);
        column.getStyleClass().add("overlay-properties-column");
        return column;
    }

    private static Label header(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("panel-header");
        return label;
    }

    private void handleUndo(KeyEvent event) {
        // Windows reports AltGr as Ctrl+Alt, and AltGr+Z types a letter on some keyboards.
        if (!event.isShortcutDown() || event.isAltDown() || event.getCode() != KeyCode.Z) {
            return;
        }
        // A field stores what was typed when it loses the focus, and that must happen before the undo.
        canvas.requestFocus();
        if (event.isShiftDown()) {
            commands.redo();
        } else {
            commands.undo();
        }
        if (!document.getWidgets().contains(state.getSelected())) {
            state.selectedProperty().set(null);
        }
        units.setValue(document.getUnitSystem());
        canvas.refresh();
        inspector.refresh();
        event.consume();
    }

    private void handleShortcut(KeyEvent event) {
        switch (event.getCode()) {
            case DELETE -> deleteSelected();
            case ESCAPE -> state.selectedProperty().set(null);
            case SPACE -> player.togglePlayPause();
            default -> {
                return;
            }
        }
        event.consume();
    }

    private void rotateSelected() {
        WidgetInstance widget = state.getSelected();
        double turned = canvas.input(widget).get(WidgetStyle.ROTATION) + 90;
        change(widget, WidgetStyle.ROTATION.key(), turned > 180 ? turned - 360 : turned);
    }

    private void flipSelected() {
        WidgetInstance widget = state.getSelected();
        change(widget, WidgetStyle.FLIPPED.key(), !canvas.input(widget).get(WidgetStyle.FLIPPED));
    }

    private void change(WidgetInstance widget, String property, Object newValue) {
        commands.execute(new ChangePropertyCommand<>(value -> widget.setProperty(property, value),
                widget.getProperties().get(property), newValue));
        inspector.refresh();
    }

    private void deleteSelected() {
        if (state.getSelected() != null) {
            delete(state.getSelected());
        }
    }

    private void delete(WidgetInstance widget) {
        commands.execute(new DeleteWidgetCommand(document, widget));
        if (widget == state.getSelected()) {
            state.selectedProperty().set(null);
        }
    }
}
