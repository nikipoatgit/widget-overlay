package com.nikipo.widgetoverlay.telemetry.parser;

import com.nikipo.widgetoverlay.telemetry.Telemetry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HexFormat;
import java.util.Set;

import static com.nikipo.widgetoverlay.telemetry.TelemetryCapability.*;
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

    // MAVLink 2 packets of what the sample files do not contain, written with a separate program that follows the
    // definition of the messages, at 10 to 20 seconds.
    private static final String AUTO =
            "0000000000989680fd0900000001010000000a00000001038004033ec7";
    private static final String MANUAL =
            "0000000001312d00fd09000000010100000000000000010380040359f6";
    private static final String STATUS =
            "0000000000989680fd1f0000000101010000000000000000000000000000ea00e02ee803000000000000000000000000328aef";
    private static final String GPS_FIX =
            "0000000000989680fd2400000001011800000000000000000000000000000000000000000000000000000000000003090000000052039ee1";
    private static final String IMU =
            "0000000000989680fd1d00000001011b000000000000000000000000000024fa000000000000000000000000003610d7cb";
    private static final String LEVEL =
            "0000000000989680fd1000000001011e0000000000000000000000000000db0fc93f3d21";
    private static final String BANKED =
            "0000000001312d00fd1000000001011e000000000000c2b8323e00000000db0fc93f21d2";
    private static final String REVERSED_ROLL =
            "0000000000a7d8c0fd1900000001011600000000803f010000005243315f52455645525345440000000009928e";
    private static final String ELEVATOR_ON_9 =
            "0000000000a7d8c0fd1900000001011600000000984101000000534552564f395f46554e4354494f4e00098b80";
    private static final String OUTPUTS =
            "0000000000989680fd17000000010124000000000000e803000000000000000000000000000000a406ad14";
    private static final String TARGET =
            "0000000000a7d8c0fd1900000001013e00000000a0410000a0400000000000000000000000000000a6fffa632a";
    private static final String CHANNELS =
            "0000000000989680fd2a000000010141000000000000a406dc054c04dc05ffff000000000000000000000000000000000000000000000000000004ffb59d";
    private static final String HUD =
            "0000000000989680fd1300000001014a0000000080400000804000000000000000005a002dcb4a";
    private static final String FASTER =
            "0000000000b71b00fd1300000001014a0000000060410000604100000000000000005a002d6894";
    private static final String BATTERY =
            "0000000000989680fd24000000010193000040010000000000000000000000000000000000000000000000000000000000000000003218a2";
    private static final String SECOND_BATTERY =
            "0000000000a7d8c0fd240000000101930000de0300000000000000000000000000000000000000000000000000000000000001000032eba9";
    private static final String SHAKING =
            "0000000000989680fd140000000101f1000000000000000000000000803f0000484100004040ae43";
    private static final String LONG_TEXT =
            "0000000000b71b00fd340000000101fd000006412074657874206f6620746865206175746f70696c6f742074686174206973206c6f6e676572207468616e2066696674792007d878";
    private static final String REST_OF_TEXT =
            "0000000000b74210fd360000000101fd0000066c65747465727300000000000000000000000000000000000000000000000000000000000000000000000000000000000000070001b5a2";
    private static final String SLOW_ANGLES =
            "0000000000989680fd1000000001010c2b00000000000000000000007042000020c29bf5";
    private static final String ANGLES =
            "0000000000b71b00fd1000000001010c2b000000000000000000000060c000000040e1f1";

    @Test
    void readsTheValuesOfRarerMessages(@TempDir Path directory) throws Exception {
        Telemetry t = parse(directory, AUTO, STATUS, GPS_FIX, IMU, LEVEL, OUTPUTS, CHANNELS, HUD, BATTERY, SHAKING,
                SLOW_ANGLES, REVERSED_ROLL, ELEVATOR_ON_9, TARGET, SECOND_BATTERY, FASTER, ANGLES, LONG_TEXT,
                REST_OF_TEXT, MANUAL, BANKED);

        assertEquals(23.4, t.autopilotLoad.latest(), 1e-4);
        assertEquals(120, t.batteryPower.latest(), 1e-3);
        assertEquals(320, t.batteryUsed.latest(), "only the first battery");
        assertEquals(0.85, t.gpsAccuracy.latest(), 1e-6);
        assertEquals(1.5, t.gForce.latest(), 1e-6);
        assertEquals(41.5, t.autopilotTemperature.latest(), 1e-4);
        assertEquals(45, t.throttle.latest());
        assertEquals(12.5f, t.vibration.latest());
        assertEquals(Set.of(1, 2, 3, 4), t.rcChannels.used().keySet());
        assertEquals("Roll", t.rcChannels.name(1));
        assertEquals(-0.5, t.stickRoll.latest(), 1e-6, "reversed");
        assertEquals(-1, t.stickThrottle.latest());
        assertEquals(Set.of(1, 9), t.servoOutputs.used().keySet());
        assertEquals("Elevator", t.servoOutputs.name(9));
        assertEquals(1700f, t.servoOutputs.used().get(9).latest());
        assertEquals("A text of the autopilot that is longer than fifty letters", t.message.sample(13_000_000));
        assertEquals("", t.message.sample(11_000_000));
    }

    @Test
    void hidesAnglesOfTheAirWhileTheAircraftIsSlow(@TempDir Path directory) throws Exception {
        Telemetry t = parse(directory, AUTO, HUD, SLOW_ANGLES, FASTER, ANGLES);
        assertTrue(Double.isNaN(t.angleOfAttack.sample(10_000_000)));
        assertEquals(-3.5f, t.angleOfAttack.latest());
        assertEquals(2, t.sideslip.latest());

        assertFalse(parse(directory, AUTO, HUD, SLOW_ANGLES).hasCapability(ANGLE_OF_ATTACK));
    }

    @Test
    void forgetsTheTargetInModesWithoutOne(@TempDir Path directory) throws Exception {
        Telemetry t = parse(directory, AUTO, LEVEL, TARGET, MANUAL, BANKED);
        assertTrue(t.hasCapability(WAYPOINT));
        assertEquals(250, t.targetDistance.sample(11_000_000));
        assertEquals(270, t.targetBearing.sample(11_000_000));
        assertTrue(Double.isNaN(t.targetDistance.sample(20_000_000)));
        assertEquals(20, t.wantedRoll.sample(11_000_000));
        assertEquals(5, t.wantedPitch.sample(11_000_000));
        assertEquals(10, t.wantedRoll.sample(20_000_000), 1e-4, "the pilot flies");

        assertFalse(parse(directory, MANUAL, BANKED, TARGET).hasCapability(WAYPOINT));
        assertTrue(parse(directory, MANUAL, BANKED).wantedRoll.isEmpty());
    }

    private static Telemetry parse(Path directory, String... packets) throws Exception {
        byte[] log = HexFormat.of().parseHex(String.join("", packets));
        return new TLogParser().parse(Files.write(directory.resolve("home.tlog"), log));
    }
}
