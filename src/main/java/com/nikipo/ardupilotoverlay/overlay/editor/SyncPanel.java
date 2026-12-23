package com.nikipo.ardupilotoverlay.overlay.editor;

import com.nikipo.ardupilotoverlay.media.Player;
import com.nikipo.ardupilotoverlay.overlay.model.OverlayDocument;
import com.nikipo.ardupilotoverlay.telemetry.Telemetry;
import com.nikipo.ardupilotoverlay.telemetry.TimedValue;
import com.nikipo.ardupilotoverlay.ui.control.NumberSpinner;
import com.nikipo.ardupilotoverlay.ui.control.TimelineSlider;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

/** Lines the telemetry up with the video. */
final class SyncPanel extends VBox {

    private static final double MAX_OFFSET_SECONDS = 86_400;

    SyncPanel(Telemetry telemetry, OverlayDocument document, Player player) {
        super(8);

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

        Button match = new Button("Match");
        match.setOnAction(event -> document.setSyncOffsetMs(Math.round(
                (events.getValue().timeUs() - telemetry.getStartTimeUs()) / 1000.0
                        - player.getCurrentTime() * 1000)));

        NumberSpinner offset = new NumberSpinner(-MAX_OFFSET_SECONDS, MAX_OFFSET_SECONDS,
                document.getSyncOffsetMs() / 1000.0, 0.1);
        offset.valueProperty()
                .addListener((observable, oldValue, newValue) -> document.setSyncOffsetMs(Math.round(newValue * 1000)));
        document.syncOffsetMsProperty().addListener(
                (observable, oldValue, newValue) -> offset.getValueFactory().setValue(newValue.longValue() / 1000.0));

        getChildren().addAll(help, new HBox(8, events, match),
                new Label("Fine adjustment (seconds)"), offset);
    }
}
