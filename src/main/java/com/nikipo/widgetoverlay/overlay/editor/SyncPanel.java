package com.nikipo.widgetoverlay.overlay.editor;

import com.nikipo.widgetoverlay.media.Player;
import com.nikipo.widgetoverlay.overlay.editor.command.ChangePropertyCommand;
import com.nikipo.widgetoverlay.overlay.editor.command.CommandStack;
import com.nikipo.widgetoverlay.overlay.model.LogSync;
import com.nikipo.widgetoverlay.overlay.model.OverlayDocument;
import com.nikipo.widgetoverlay.telemetry.FlightEvents;
import com.nikipo.widgetoverlay.telemetry.Telemetry;
import com.nikipo.widgetoverlay.telemetry.TimedValue;
import com.nikipo.widgetoverlay.ui.control.NumberSpinner;
import com.nikipo.widgetoverlay.ui.control.TimelineSlider;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.WeakChangeListener;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.ToDoubleFunction;

/** Lines the telemetry up with the video. */
final class SyncPanel extends ScrollPane {

    private static final double MAX_OFFSET_SECONDS = 86_400;
    private static final int OFFSET_DECIMALS = 3;
    private static final int SPEED_DECIMALS = 6;

    private final Telemetry telemetry;
    private final OverlayDocument document;
    private final CommandStack commands;
    private final LogTimeline timeline;
    /** Each shows the current value in its field. */
    private final List<Runnable> fieldUpdates = new ArrayList<>();
    /** The document outlives the editor and holds this only weakly, so that a closed panel is not kept. */
    private final ChangeListener<LogSync> syncListener = (observable, oldValue, newValue) -> showSync();
    private boolean updating;
    /** Touchpads report many small movements. This is what is left of the last step. */
    private double scrolled;

    SyncPanel(Telemetry telemetry, OverlayDocument document, CommandStack commands, Player player) {
        this.telemetry = telemetry;
        this.document = document;
        this.commands = commands;
        timeline = new LogTimeline(document, player, telemetry.getDurationSeconds());

        Label help =
                new Label("Pause the video at a moment you recognise, choose the same moment here, and press Match. "
                        + "Or set the offset: how far the log is when the video starts.");
        help.setWrapText(true);
        help.getStyleClass().add("secondary-label");

        double videoStart = player.getStart();
        HBox fields = new HBox(16,
                field("Offset (s)", -MAX_OFFSET_SECONDS, MAX_OFFSET_SECONDS, 0.1, OFFSET_DECIMALS,
                        sync -> sync.logSeconds(videoStart), (sync, seconds) -> sync.matching(seconds, videoStart)),
                field("Speed (\u00d7)", LogSync.MIN_SPEED, LogSync.MAX_SPEED, 0.01, SPEED_DECIMALS,
                        LogSync::speed, (sync, speed) -> sync.withSpeed(speed, videoStart)));

        VBox content = new VBox(12, createTimelineRow(), help, createMatchRow(player), fields);
        setFitToWidth(true);
        // A scroll pane would keep the key for itself.
        addEventHandler(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.SPACE) {
                player.togglePlayPause();
                event.consume();
            }
        });
        setContent(content);
        document.syncProperty().addListener(new WeakChangeListener<>(syncListener));
        showSync();
    }

    private Node createTimelineRow() {
        VBox names = new VBox(LogTimeline.GAP, rowName("Video"), rowName("Log"));
        HBox.setHgrow(timeline, Priority.ALWAYS);
        return new HBox(12, names, timeline);
    }

    private static Label rowName(String text) {
        Label name = new Label(text);
        name.setMinSize(USE_PREF_SIZE, LogTimeline.ROW_HEIGHT);
        return name;
    }

    private Node createMatchRow(Player player) {
        ComboBox<TimedValue<String>> events = new ComboBox<>();
        events.getItems().setAll(FlightEvents.find(telemetry));
        events.setConverter(new StringConverter<>() {
            @Override
            public String toString(TimedValue<String> event) {
                return event == null ? "" : event.value() + "  "
                        + TimelineSlider.format(secondsIntoLog(event));
            }

            @Override
            public TimedValue<String> fromString(String text) {
                return null; // the list is not editable
            }
        });
        events.valueProperty().addListener(
                (observable, oldValue, event) -> timeline.showEvent(secondsIntoLog(event)));
        events.getSelectionModel().selectFirst();

        Button match = new Button("Match");
        match.setOnAction(event -> change(
                document.getSync().matching(secondsIntoLog(events.getValue()), player.getCurrentTime())));
        HBox row = new HBox(8, events, match);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private double secondsIntoLog(TimedValue<String> event) {
        return (event.timeUs() - telemetry.getStartTimeUs()) / 1_000_000.0;
    }

    private Node field(String name, double min, double max, double step, int decimals,
                       ToDoubleFunction<LogSync> read, BiFunction<LogSync, Double, LogSync> write) {
        NumberSpinner spinner = new NumberSpinner(min, max, min, step);
        spinner.setPrefWidth(130);
        double precision = Math.pow(10, decimals);
        fieldUpdates.add(() -> spinner.getValueFactory()
                .setValue(Math.round(read.applyAsDouble(document.getSync()) * precision) / precision));
        spinner.valueProperty().addListener((observable, oldValue, value) -> {
            if (!updating) {
                change(write.apply(document.getSync(), value));
                // The value may have been limited.
                showSync();
            }
        });
        spinner.addEventFilter(ScrollEvent.SCROLL, event -> scroll(spinner, event));
        spinner.setTooltip(new Tooltip("Turn the mouse wheel to change it. Hold Shift for larger steps."));
        Label label = new Label(name);
        label.setLabelFor(spinner);
        return new VBox(4, label, spinner);
    }

    private void scroll(NumberSpinner spinner, ScrollEvent event) {
        // The panel must not scroll as well.
        event.consume();
        // With Shift, some systems report a sideways movement.
        scrolled += event.getDeltaY() == 0 ? event.getDeltaX() : event.getDeltaY();
        int steps = (int) (scrolled / event.getMultiplierY());
        scrolled -= steps * event.getMultiplierY();
        if (steps != 0) {
            spinner.commitValue();
            spinner.increment(event.isShiftDown() ? 10 * steps : steps);
        }
    }

    private void change(LogSync sync) {
        if (!sync.equals(document.getSync())) {
            commands.execute(new ChangePropertyCommand<>(document::setSync, document.getSync(), sync));
        }
    }

    private void showSync() {
        // The fields report every new value, also those that do not come from the user.
        updating = true;
        fieldUpdates.forEach(Runnable::run);
        updating = false;
        timeline.requestLayout();
    }
}
