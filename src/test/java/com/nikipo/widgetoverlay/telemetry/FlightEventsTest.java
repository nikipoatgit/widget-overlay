package com.nikipo.widgetoverlay.telemetry;

import org.junit.jupiter.api.Test;

import java.util.List;

import static com.nikipo.widgetoverlay.telemetry.TelemetryCapability.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

class FlightEventsTest {

    private static final long SECOND = 1_000_000;

    private final Telemetry telemetry = new Telemetry();

    @Test
    void armingIsAnEventOnlyWhenItChanges() {
        boolean[] armed = {false, false, true, true, false};
        for (int i = 0; i < armed.length; i++) {
            telemetry.add(ARMED, telemetry.armed, i * SECOND, armed[i]);
        }

        assertEquals(List.of("0 Log start", "2 Armed", "4 Disarmed"), events());
    }

    @Test
    void findsThrottleMovementTakeoffAndLanding() {
        addHeights(0, 0, 1, 3, 8, 50, 6, 3, 1, 0);
        float[] speeds = {0.4f, 0.8f, 5, 12, 15, 15, 14, 8, 2, 0};
        int[] throttle = {0, 60, 90, 90, 70, 0, 80, 20, 0, 0};
        for (int i = 0; i < speeds.length; i++) {
            telemetry.add(GROUND_SPEED, telemetry.groundSpeed, i * SECOND, speeds[i]);
            telemetry.throttle.add(i * SECOND, (float) throttle[i]);
        }

        assertEquals(
                List.of("0 Log start", "0 Throttle up", "1 Starts moving", "2 Takeoff", "8 Landing"),
                events());
    }

    @Test
    void looksAtEachFlightAfterItsArming() {
        addHeights(0, 9, 0, 0, 9, 0);
        boolean[] armed = {true, true, false, true, true, false};
        for (int i = 0; i < armed.length; i++) {
            telemetry.add(ARMED, telemetry.armed, i * SECOND, armed[i]);
        }

        assertEquals(List.of("0 Log start", "0 Takeoff", "2 Disarmed", "2 Landing", "3 Armed", "3 Takeoff",
                "5 Disarmed", "5 Landing"), events());
    }

    @Test
    void theDriftOfAParkedAircraftIsNoTakeoff() {
        for (int i = 0; i < 300; i++) {
            telemetry.add(RELATIVE_ALTITUDE, telemetry.relativeAltitude, i * SECOND, i * 0.02f);
        }
        telemetry.add(RELATIVE_ALTITUDE, telemetry.relativeAltitude, 300 * SECOND, 12f);

        assertEquals(List.of("0 Log start", "299 Takeoff"), events());
    }

    @Test
    void aLogThatStartsInTheAirHasNoTakeoff() {
        addHeights(80, 90, 40, 1);

        assertEquals(List.of("0 Log start", "3 Landing"), events());
    }

    @Test
    void measuresFromTheGroundWithoutAHeightAboveHome() {
        float[] altitudes = {500, 501, 510, 501};
        for (int i = 0; i < altitudes.length; i++) {
            telemetry.add(ALTITUDE, telemetry.altitude, i * SECOND, altitudes[i]);
        }

        assertEquals(List.of("0 Log start", "1 Takeoff", "3 Landing"), events());
    }

    private void addHeights(float... heights) {
        for (int i = 0; i < heights.length; i++) {
            telemetry.add(RELATIVE_ALTITUDE, telemetry.relativeAltitude, i * SECOND, heights[i]);
        }
    }

    private List<String> events() {
        return FlightEvents.find(telemetry).stream().map(event -> event.timeUs() / SECOND + " " + event.value())
                .toList();
    }
}
