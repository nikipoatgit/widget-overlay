package com.nikipo.widgetoverlay.overlay.editor;

import com.nikipo.widgetoverlay.media.Player;
import com.nikipo.widgetoverlay.overlay.editor.command.ChangePropertyCommand;
import com.nikipo.widgetoverlay.overlay.editor.command.CommandStack;
import com.nikipo.widgetoverlay.overlay.model.OverlayDocument;
import com.nikipo.widgetoverlay.telemetry.Telemetry;
import com.nikipo.widgetoverlay.telemetry.TimedValue;
import com.nikipo.widgetoverlay.ui.control.NumberSpinner;
import com.nikipo.widgetoverlay.ui.control.TimelineSlider;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.WeakChangeListener;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

/** Lines the telemetry up with the video. */
final class SyncPanel extends VBox {

    private static final double MAX_OFFSET_SECONDS = 86_400;

    private final OverlayDocument document;
    private final CommandStack commands;
    /** The document outlives the editor and holds this only weakly, so that a closed panel is not kept. */
    private final ChangeListener<Number> offsetListener;

    SyncPanel(Telemetry telemetry, OverlayDocument document, CommandStack commands, Player player) {
        super(8);
        this.document = document;
        this.commands = commands;

        Label help = new Label("Pause the video where something recognisable happens, "
                + "choose the same moment in the telemetry, then press Match.");
        help.setWrapText(true);

        ComboBox<TimedValue<String>> events = new ComboBox<>();
        events.getItems().setAll(telemetry.getEvents());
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

            private double secondsIntoLog(TimedValue<String> event) {
                return (event.timeUs() - telemetry.getStartTimeUs()) / 1_000_000.0;
            }
        });
        events.getSelectionModel().selectFirst();

        NumberSpinner offset = new NumberSpinner(-MAX_OFFSET_SECONDS, MAX_OFFSET_SECONDS,
                document.getSyncOffsetMs() / 1000.0, 0.1);
        offset.valueProperty()
                .addListener((observable, oldValue, newValue) -> changeOffset(newValue));
        offsetListener =
                (observable, oldValue, newValue) -> offset.getValueFactory().setValue(newValue.longValue() / 1000.0);
        document.syncOffsetMsProperty().addListener(new WeakChangeListener<>(offsetListener));

        Button match = new Button("Match");
        match.setOnAction(event -> changeOffset(
                (events.getValue().timeUs() - telemetry.getStartTimeUs()) / 1_000_000.0 - player.getCurrentTime()));

        getChildren().addAll(help, new HBox(8, events, match),
                new Label("Fine adjustment (seconds)"), offset);
    }

    private void changeOffset(double seconds) {
        long offsetMs = Math.round(Math.clamp(seconds, -MAX_OFFSET_SECONDS, MAX_OFFSET_SECONDS) * 1000);
        // The number field also reports values that it got from the document.
        if (offsetMs != document.getSyncOffsetMs()) {
            commands.execute(new ChangePropertyCommand<>(
                    document::setSyncOffsetMs, document.getSyncOffsetMs(), offsetMs));
        }
    }
}
