package com.nikipo.widgetoverlay.telemetry;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TelemetryTest {

    private final Telemetry telemetry = new Telemetry();

    @Test
    void rollPassesThrough180WhenInverted() {
        telemetry.add(TelemetryCapability.ROLL_PITCH, telemetry.roll, 0, 175f);
        telemetry.add(TelemetryCapability.ROLL_PITCH, telemetry.roll, 100, -175f);

        assertEquals(177.5, telemetry.roll.sample(25), 1e-6);
        assertEquals(-177.5, telemetry.roll.sample(75), 1e-6);
    }

    @Test
    void eventsAreTheMomentsOfChange() {
        boolean[] armed = {false, false, true, true, false};
        for (int i = 0; i < armed.length; i++) {
            telemetry.add(TelemetryCapability.ARMED, telemetry.armed, i, armed[i]);
        }

        assertEquals(List.of(new TimedValue<>(0, "Log start"), new TimedValue<>(2, "Armed"),
                new TimedValue<>(4, "Disarmed")), telemetry.getEvents());
    }
}
