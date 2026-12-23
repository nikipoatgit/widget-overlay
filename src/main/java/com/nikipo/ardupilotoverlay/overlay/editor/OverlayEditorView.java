package com.nikipo.ardupilotoverlay.overlay.editor;

import com.nikipo.ardupilotoverlay.media.ClockPlayer;
import com.nikipo.ardupilotoverlay.media.Player;
import com.nikipo.ardupilotoverlay.media.VideoEngine;
import com.nikipo.ardupilotoverlay.media.VideoInfo;
import com.nikipo.ardupilotoverlay.media.VideoPlayer;
import com.nikipo.ardupilotoverlay.overlay.WidgetRegistry;
import com.nikipo.ardupilotoverlay.overlay.editor.command.ChangePropertyCommand;
import com.nikipo.ardupilotoverlay.overlay.editor.command.CommandStack;
import com.nikipo.ardupilotoverlay.overlay.editor.command.DeleteWidgetCommand;
import com.nikipo.ardupilotoverlay.overlay.model.OverlayDocument;
import com.nikipo.ardupilotoverlay.overlay.model.UnitSystem;
import com.nikipo.ardupilotoverlay.overlay.model.WidgetInstance;
import com.nikipo.ardupilotoverlay.overlay.widget.WidgetStyle;
import com.nikipo.ardupilotoverlay.project.Project;
import com.nikipo.ardupilotoverlay.settings.Settings;
import com.nikipo.ardupilotoverlay.telemetry.Telemetry;
import com.nikipo.ardupilotoverlay.ui.control.Dialogs;
import com.nikipo.ardupilotoverlay.ui.control.VideoStage;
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

/** The overlay page: video with widgets, playback controls, and editing panels. */
public final class OverlayEditorView extends BorderPane implements AutoCloseable {
    private final EditorState state = new EditorState(Settings.getInstance());
    private final CommandStack commands = new CommandStack();
    private final WidgetRegistry registry = new WidgetRegistry();
    private final OverlayDocument document;
    private final VideoInfo videoInfo;
    private final OverlayCanvas canvas;
    private final InspectorPanel inspector;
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
        SplitPane left = new SplitPane(video,
                new OverlayToolsPanel(telemetry, document, state, registry, commands, player,
                        (type, style) -> canvas.add(type, style, synchronizer.currentValue(type)),
                        this::delete));
        left.setOrientation(Orientation.VERTICAL);
        left.setDividerPositions(0.72);

        SplitPane main = new SplitPane(left, createSettings(exportAction));
        main.setDividerPositions(0.73);
        setCenter(main);

        addEventHandler(KeyEvent.KEY_PRESSED, this::handleShortcut);
        synchronizer.start();
    }

    @Override
    public void close() {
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
        ComboBox<UnitSystem> units = new ComboBox<>();
        units.getItems().setAll(UnitSystem.values());
        units.setValue(document.getUnitSystem());
        units.valueProperty().addListener((observable, oldValue, value) -> {
            document.setUnitSystem(value);
            // The usual ends of scales depend on the unit.
            inspector.refresh();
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

    private void handleShortcut(KeyEvent event) {
        if (event.isShortcutDown() && event.getCode() == KeyCode.Z) {
            if (event.isShiftDown()) {
                commands.redo();
            } else {
                commands.undo();
            }
            if (!document.getWidgets().contains(state.getSelected())) {
                state.selectedProperty().set(null);
            }
            canvas.refresh();
            inspector.refresh();
        } else if (event.getCode() == KeyCode.DELETE) {
            deleteSelected();
        } else if (event.getCode() == KeyCode.ESCAPE) {
            state.selectedProperty().set(null);
        } else if (event.getCode() == KeyCode.SPACE) {
            player.togglePlayPause();
        } else {
            return;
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
