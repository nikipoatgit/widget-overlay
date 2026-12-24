package com.nikipo.widgetoverlay.telemetry.parser;

import com.nikipo.widgetoverlay.telemetry.Telemetry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HexFormat;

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

    // MAVLink 2 packets written with pymavlink.
    private static final String DISARMED = "00000000000f4240fd09000000010100000000000000010300040337db";
    private static final String ARMED = "00000000002dc6c0fd09000000010100000000000000010380040359f6";
    private static final String HOME_AT_START = "00000000001e8480fd0b0000000101f20000806c23eb8098cf5840e9085062";
    private static final String HOME_AT_LANDING = "00000000003d0900fd0b0000000101f2000000d68aea8098cf5800c409572f";

    @Test
    void keepsTheHomeOfTheFlightWhenItMovesAfterLanding(@TempDir Path directory) throws Exception {
        // The new home can arrive before the heartbeat that says the vehicle is disarmed.
        Telemetry t = parse(directory, DISARMED, HOME_AT_START, ARMED, HOME_AT_LANDING, DISARMED,
                HOME_AT_LANDING, DISARMED);

        assertEquals(-35, t.getHome().latitudeDegrees(), 1e-9);
        assertEquals(584, t.getHome().altitudeMeters(), 1e-9);
    }

    @Test
    void readsAHomeThatIsTheLastPacket(@TempDir Path directory) throws Exception {
        assertEquals(-35, parse(directory, ARMED, HOME_AT_START).getHome().latitudeDegrees(), 1e-9);
        assertEquals(-36, parse(directory, ARMED, DISARMED, HOME_AT_LANDING).getHome().latitudeDegrees(), 1e-9);
    }

    private static Telemetry parse(Path directory, String... packets) throws Exception {
        byte[] log = HexFormat.of().parseHex(String.join("", packets));
        return new TLogParser().parse(Files.write(directory.resolve("home.tlog"), log));
    }
}
