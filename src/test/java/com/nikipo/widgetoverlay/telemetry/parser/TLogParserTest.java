package com.nikipo.widgetoverlay.telemetry.parser;

import com.nikipo.widgetoverlay.telemetry.Telemetry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The sample files were written with pymavlink, the reference implementation:
 * 11 seconds of an ArduPlane that arms at 3 s and switches from FBWA to RTL at
 * 6 s, mixed with ground station heartbeats and some damaged bytes at 4 s.
 */
class TLogParserTest {

    @ParameterizedTest
    @ValueSource(strings = {"mavlink1.tlog", "mavlink2.tlog"})
    void readsBothMavlinkVersions(String name) throws Exception {
        Telemetry t = new TLogParser().parse(Path.of("src/test/resources", name));
        long start = t.getStartTimeUs();

        assertEquals(1_700_000_000_000_000L, start);
        assertEquals(10, t.getDurationSeconds(), 1e-6);
        assertEquals(11, t.roll.size(), "damaged bytes must not lose packets");
        assertEquals(5, t.roll.sample(start + 5_000_000), 1e-3);
        assertEquals(-5, t.pitch.sample(start + 5_000_000), 1e-3);
        assertEquals(350, t.heading.sample(start), 1e-3);
        assertEquals(19.5208441, t.latitude.sample(start), 1e-9);
        assertEquals(10, t.relativeAltitude.latest(), 1e-3);
        assertEquals(15.5, t.airSpeed.sample(start), 1e-3);
        assertEquals(1.5, t.climbRate.sample(start), 1e-3);
        assertEquals(12.5, t.batteryVoltage.latest(), 1e-3);
        assertEquals(15.5, t.batteryCurrent.latest(), 1e-3);
        assertEquals(80, t.batteryRemaining.latest());
        assertEquals(14, t.satellites.latest());
        assertEquals(270, t.windDirection.latest(), 1e-3);
        assertEquals("FBWA", t.flightMode.sample(start));
        assertEquals("RTL", t.flightMode.latest());
        assertFalse(t.armed.sample(start + 2_000_000));
        assertTrue(t.armed.sample(start + 3_000_000));
    }

    @Test
    void rejectsFilesWithoutTelemetry(@TempDir Path directory) throws Exception {
        Path file = Files.writeString(directory.resolve("bad.tlog"), "this is not a telemetry log at all");
        assertThrows(ParserException.class, () -> new TLogParser().parse(file));
    }

    @Test
    void doesNotNameTheModesOfOtherAutopilots(@TempDir Path directory) throws Exception {
        // One MAVLink 1 heartbeat of an armed PX4 copter, written by hand.
        byte[] heartbeat = {0, 0, 0, 0, 0, 0, 0, 0, -2, 9, 0, 1, 1, 0,
                0, 0, 4, 3, 2, 12, -128, 4, 3, -14, -19};
        Telemetry t = new TLogParser().parse(Files.write(directory.resolve("px4.tlog"), heartbeat));

        assertTrue(t.armed.latest());
        assertTrue(t.flightMode.isEmpty());
    }
}
