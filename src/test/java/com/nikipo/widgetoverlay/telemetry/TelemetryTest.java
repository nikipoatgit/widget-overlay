package com.nikipo.widgetoverlay.telemetry;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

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
    void newValuesDoNotMoveTheStartThatSyncsCountFrom() {
        telemetry.addExtra(TelemetryCapability.G_FORCE, telemetry.gForce, 100, 1f);
        telemetry.addExtra(TelemetryCapability.G_FORCE, telemetry.gForce, 3_000_100, null);
        telemetry.addExtra(TelemetryCapability.G_FORCE, telemetry.gForce, 2_000_100, 2f);
        assertEquals(100, telemetry.getStartTimeUs(), "there is nothing else");
        assertEquals(2, telemetry.getDurationSeconds());

        telemetry.add(TelemetryCapability.ROLL_PITCH, telemetry.roll, 200, 0f);
        assertEquals(200, telemetry.getStartTimeUs());
        assertEquals(0, telemetry.getDurationSeconds());
        assertTrue(telemetry.hasCapability(TelemetryCapability.G_FORCE));
    }

    @Test
    void valuesThatAreNeverKnownAreNotAvailable() {
        ContinuousTimeSeries<Float> collected = new ContinuousTimeSeries<>(Interpolation.LINEAR);
        collected.add(0, Float.NaN);
        telemetry.addExtra(TelemetryCapability.SIDESLIP, telemetry.sideslip, collected);
        assertFalse(telemetry.hasCapability(TelemetryCapability.SIDESLIP));

        collected.add(10, 1f);
        telemetry.addExtra(TelemetryCapability.SIDESLIP, telemetry.sideslip, collected);
        assertTrue(telemetry.hasCapability(TelemetryCapability.SIDESLIP));
        assertTrue(Double.isNaN(telemetry.sideslip.sample(5)));
    }

    @Test
    void aDirectionNeedsAHeading() {
        telemetry.addExtra(TelemetryCapability.WAYPOINT, telemetry.targetDistance, 0, 5f);
        assertFalse(telemetry.hasCapability(TelemetryCapability.WAYPOINT));
        telemetry.add(TelemetryCapability.HEADING, telemetry.heading, 0, 5f);
        assertTrue(telemetry.hasCapability(TelemetryCapability.WAYPOINT));
    }

    @Test
    void listsChannelsThatHadASignal() {
        telemetry.addChannel(TelemetryCapability.RC_CHANNELS, 5, 0, 0);
        telemetry.addChannel(TelemetryCapability.RC_CHANNELS, 7, 0, 0);
        assertFalse(telemetry.hasCapability(TelemetryCapability.RC_CHANNELS));

        telemetry.addChannel(TelemetryCapability.RC_CHANNELS, 7, 10, 1500);
        assertTrue(telemetry.hasCapability(TelemetryCapability.RC_CHANNELS));
        assertFalse(telemetry.hasCapability(TelemetryCapability.SERVO_OUTPUTS));
        assertEquals(List.of(7), List.copyOf(telemetry.rcChannels.used().keySet()));
        assertEquals(Double.NaN, telemetry.rcChannels.used().get(7).sample(0), "it had none at first");
        assertEquals(Double.NaN, telemetry.rcChannels.used().get(7).sample(5), "nothing is made up in between");
        assertEquals(1500, telemetry.rcChannels.used().get(7).sample(10));
        assertEquals("", telemetry.rcChannels.name(7));
    }
}
