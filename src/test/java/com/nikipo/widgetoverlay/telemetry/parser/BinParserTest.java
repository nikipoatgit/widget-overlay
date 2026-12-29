package com.nikipo.widgetoverlay.telemetry.parser;

import com.nikipo.widgetoverlay.telemetry.ContinuousTimeSeries;
import com.nikipo.widgetoverlay.telemetry.FlightEvents;
import com.nikipo.widgetoverlay.telemetry.Telemetry;
import com.nikipo.widgetoverlay.telemetry.TimedValue;
import com.nikipo.widgetoverlay.telemetry.Waypoint;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.stream.DoubleStream;

import static com.nikipo.widgetoverlay.telemetry.TelemetryCapability.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Checks the parser against a real ArduPlane log, and small written ones for what that log does not contain. */
class BinParserTest {

    private static Telemetry telemetry;

    @BeforeAll
    static void parseSampleLog() throws Exception {
        telemetry = new BinParser().parse(Path.of("src/test/resources/logs/arduplane.bin"));
    }

    @Test
    void reportsOnlyChannelsFoundInTheLog() {
        assertEquals(EnumSet.of(ROLL_PITCH, HEADING, LATITUDE, LONGITUDE, ALTITUDE, RELATIVE_ALTITUDE,
                GROUND_SPEED, BATTERY_VOLTAGE, BATTERY_CURRENT, BATTERY_REMAINING, HOME, FLIGHT_MODE,
                ARMED, GPS, SATELLITES, CLIMB_RATE, AIR_SPEED, WIND_SPEED, WIND_DIRECTION, THROTTLE, BATTERY_USED,
                BATTERY_POWER, G_FORCE, VIBRATION, ANGLE_OF_ATTACK, SIDESLIP, GPS_ACCURACY, HEIGHT_ABOVE_GROUND,
                AUTOPILOT_LOAD, AUTOPILOT_TEMPERATURE, MESSAGE, RC_STICKS, RC_CHANNELS, SERVO_OUTPUTS,
                CONTROL_SURFACES, WAYPOINT), telemetry.getCapabilities());
    }

    @Test
    void readsAttitude() {
        assertEquals(913, telemetry.roll.size());
        assertEquals(new TimedValue<>(438077661L, 3.6212995f), telemetry.roll.getBuffer().getFirst());
        assertEquals(-2.8591502f, telemetry.pitch.getBuffer().getFirst().value());
        assertEquals(279.5974f, telemetry.heading.getBuffer().getFirst().value());
    }

    @Test
    void readsPosition() {
        assertEquals(785, telemetry.latitude.size());
        assertEquals(19.5208509, telemetry.latitude.getBuffer().getFirst().value(), 1e-9);
        assertEquals(73.9725729, telemetry.longitude.getBuffer().getFirst().value(), 1e-9);
        assertEquals(642.43, telemetry.altitude.getBuffer().getFirst().value(), 1e-3);
        assertEquals(19.5208543, telemetry.getHome().latitudeDegrees(), 1e-7);
    }

    @Test
    void namesFlightModesForTheVehicleType() {
        assertEquals(List.of("FBWA", "RTL", "FBWA"),
                telemetry.flightMode.getBuffer().stream().map(TimedValue::value).toList());
    }

    @Test
    void startsDisarmedWhenTheLogOnlyRecordsArming() {
        assertEquals(false, telemetry.armed.sample(telemetry.getStartTimeUs()));
        assertEquals(true, telemetry.armed.latest());
    }

    @Test
    void startsWithTheArmingWhenNothingIsRecordedBefore(@TempDir Path directory) throws Exception {
        Log log = attitudeLog().format(2, "EV", "QB", "TimeUS,Id").format(3, "RAD", "QB", "TimeUS,RSSI")
                .record(3, 4_000_000L, (byte) 127).record(2, 5_000_000L, (byte) 10).record(1, 6_000_000L, 1f);
        Telemetry telemetry = log.parse(directory);

        assertEquals(4_000_000, telemetry.getStartTimeUs());
        assertEquals(true, telemetry.armed.latest());
    }

    @Test
    void readsOnlyTheFirstOfSeveralBatteries() {
        assertEquals(930, telemetry.batteryVoltage.size());
    }

    @Test
    void knowsWhenTheLogStartsAndWhatHappened() {
        assertEquals(438077661L, telemetry.getStartTimeUs());
        assertEquals(474.7, telemetry.getDurationSeconds(), 0.5);
        assertEquals(
                List.of("Log start", "Mode FBWA", "Armed", "Throttle up", "Starts moving", "Takeoff",
                        "Landing", "Mode RTL", "Mode FBWA"),
                FlightEvents.find(telemetry).stream().map(TimedValue::value).toList());
    }

    @Test
    void readsTheValuesOfTheAutopilot() {
        assertSeries(telemetry.batteryUsed, 930, 45.912);
        assertEquals(131.064, telemetry.batteryUsed.latest(), 1e-3);
        assertSeries(telemetry.batteryPower, 930, 1.823);
        assertEquals(61.67, values(telemetry.batteryPower).max().orElseThrow(), 1e-2);
        assertSeries(telemetry.gForce, 947, 1.0089);
        assertEquals(-0.909, values(telemetry.gForce).min().orElseThrow(), 1e-3);
        assertEquals(1.876, values(telemetry.gForce).max().orElseThrow(), 1e-3);
        assertSeries(telemetry.vibration, 913, 0.0551);
        assertSeries(telemetry.gpsAccuracy, 785, 0.63);
        assertSeries(telemetry.heightAboveGround, 913, 0.19);
        assertSeries(telemetry.autopilotLoad, 95, 11.4);
        assertSeries(telemetry.autopilotTemperature, 947, 37.077);
        assertSeries(telemetry.throttle, 913, 0);
        assertSeries(telemetry.wantedRoll, 913, 0.27);
        assertSeries(telemetry.wantedPitch, 913, -8.29);
    }

    @Test
    void fillsMissingValuesFromOtherMessages() {
        assertSeries(telemetry.climbRate, 941, 0.0956);
        assertSeries(telemetry.airSpeed, 913, 0);
        assertEquals(30.52, values(telemetry.airSpeed).max().orElseThrow(), 1e-2);
        assertTrue(telemetry.isEstimated(AIR_SPEED));
        assertFalse(telemetry.isEstimated(CLIMB_RATE));

        assertEquals(913, telemetry.windSpeed.size());
        double[] speeds = values(telemetry.windSpeed).filter(Double::isFinite).toArray();
        double[] directions = values(telemetry.windDirection).filter(Double::isFinite).toArray();
        assertEquals(219, speeds.length);
        assertEquals(1.658, speeds[0], 1e-3);
        assertEquals(5.5, directions[0], 0.05);
        assertEquals(3.916, telemetry.windSpeed.latest(), 1e-3);
        assertEquals(275.1, telemetry.windDirection.latest(), 0.05);
        assertTrue(telemetry.isEstimated(WIND_SPEED));
    }

    @Test
    void readsTheControls() {
        assertSeries(telemetry.stickRoll, 913, 0.006);
        assertSeries(telemetry.stickPitch, 913, -0.25);
        assertSeries(telemetry.stickThrottle, 913, -1);
        assertSeries(telemetry.stickYaw, 913, 1);
        assertSeries(telemetry.aileron, 913, -0.169);
        assertSeries(telemetry.elevator, 913, -0.210);
        assertSeries(telemetry.rudder, 913, 0.916);
        assertSeries(telemetry.flap, 913, 0.74);
        assertEquals(List.of(1, 2, 3, 4, 9, 10), List.copyOf(telemetry.servoOutputs.used().keySet()));
        assertEquals(List.of("Aileron", "Aileron", "Throttle", "Flap", "Elevator", "Rudder"),
                telemetry.servoOutputs.used().keySet().stream().map(telemetry.servoOutputs::name).toList());
        assertEquals(14, telemetry.rcChannels.used().size());
        assertEquals(913, telemetry.rcChannels.used().get(14).size());
        assertEquals("Throttle", telemetry.rcChannels.name(3));
        assertEquals("", telemetry.rcChannels.name(5));
    }

    @Test
    void readsTheTargetOnlyWhereThereIsOne() {
        assertTrue(Double.isNaN(telemetry.targetDistance.sample(700_000_000)));
        assertEquals(8.066, telemetry.targetDistance.sample(808_763_247), 1e-3);
        assertEquals(325.88, telemetry.targetBearing.sample(808_763_247), 1e-2);
        assertEquals(List.of(), telemetry.getWaypoints(), "home is not a waypoint");
    }

    @Test
    void readsMessagesOfTheFlight() {
        assertEquals(List.of(new TimedValue<>(470503827L, "Throttle armed"),
                new TimedValue<>(799223580L, "Autoland direction= 243"),
                new TimedValue<>(807423375L, "AHRS: DCM active"), new TimedValue<>(901922835L, "AHRS: EKF3 active")),
                telemetry.message.getBuffer().stream().filter(message -> !message.value().isEmpty()).toList());
        assertEquals("", telemetry.message.sample(telemetry.getStartTimeUs()));
        assertEquals("", telemetry.message.sample(480_000_000));
    }

    @Test
    void hidesAnglesOfTheAirWhileTheAircraftIsSlow() {
        assertEquals(926, telemetry.angleOfAttack.size());
        for (TimedValue<Float> angle : telemetry.angleOfAttack.getBuffer()) {
            assertEquals(telemetry.airSpeed.sample(angle.timeUs()) >= 5, Float.isFinite(angle.value()));
        }
    }

    private static void assertSeries(ContinuousTimeSeries<Float> series, int size, double first) {
        assertEquals(size, series.size());
        assertEquals(first, series.getBuffer().getFirst().value(), 1e-3);
    }

    private static DoubleStream values(ContinuousTimeSeries<Float> series) {
        return series.getBuffer().stream().mapToDouble(TimedValue::value);
    }

    @Test
    void prefersSensorsToEstimates(@TempDir Path directory) throws Exception {
        Log log = attitudeLog().format(2, "CTUN", "QffB", "TimeUS,CRt,As,AsT").format(3, "BARO", "QBf", "TimeUS,I,CRt")
                .format(4, "ARSP", "Qf", "TimeUS,Airspeed").format(5, "XKF2", "QBff", "TimeUS,C,VWN,VWE")
                .format(6, "WIND", "Qff", "TimeUS,Speed,Direction").record(1, 1L, 0f)
                .record(5, 2L, (byte) 0, 0f, -3f).record(5, 2L, (byte) 1, 9f, 9f).record(3, 2L, (byte) 0, 7f);
        Telemetry estimated = log.parse(directory);
        assertEquals(3, estimated.windSpeed.latest());
        assertEquals(90, estimated.windDirection.latest(), 1e-4, "it blows to the west");
        assertEquals(1, estimated.windSpeed.size(), "only the first filter");
        assertEquals(7, estimated.climbRate.latest());

        log.record(2, 3L, 1f, 20f, (byte) 1);
        Telemetry measured = log.parse(directory);
        assertEquals(20, measured.airSpeed.latest());
        assertFalse(measured.isEstimated(AIR_SPEED));

        log.record(4, 4L, 21f).record(6, 4L, 5f, 180f).record(2, 5L, 1f, 20f, (byte) 3);
        Telemetry telemetry = log.parse(directory);
        assertEquals(1, telemetry.climbRate.latest());
        assertEquals(21, telemetry.airSpeed.latest());
        assertEquals(1, telemetry.airSpeed.size());
        assertEquals(5, telemetry.windSpeed.latest());
        assertFalse(telemetry.isEstimated(AIR_SPEED) || telemetry.isEstimated(WIND_SPEED));
    }

    @Test
    void doesNotShowUnknownValuesAsZero(@TempDir Path directory) throws Exception {
        Log log = attitudeLog().format(2, "CTUN", "QffB", "TimeUS,CRt,As,AsT").format(3, "GPA", "QBf", "TimeUS,I,HAcc")
                .record(1, 1L, 0f).record(2, 2L, 1f, 0f, (byte) 0).record(3, 2L, (byte) 0, 0f);
        Telemetry unknown = log.parse(directory);
        assertFalse(unknown.hasCapability(AIR_SPEED));
        assertFalse(unknown.hasCapability(GPS_ACCURACY));

        Telemetry later = log.record(2, 3L, 1f, 20f, (byte) 1).record(3, 3L, (byte) 0, 1.5f).parse(directory);
        assertEquals(Double.NaN, later.airSpeed.sample(2));
        assertEquals(20, later.airSpeed.sample(3));
        assertFalse(later.isEstimated(AIR_SPEED));
        assertEquals(Double.NaN, later.gpsAccuracy.sample(2));
        assertEquals(1.5, later.gpsAccuracy.sample(3));
    }

    @Test
    void readsTheHeightAboveGroundFromTheFilterInUse(@TempDir Path directory) throws Exception {
        Telemetry t = attitudeLog().format(2, "XKF5", "QBf", "TimeUS,C,HAGL").record(1, 1L, 0f)
                .record(2, 2L, (byte) 0, 10f).record(2, 3L, (byte) 1, 12f).parse(directory);
        assertEquals(12, t.heightAboveGround.latest());
    }

    @Test
    void newValuesDoNotMoveTheStartOfTheLog(@TempDir Path directory) throws Exception {
        Log log = attitudeLog().format(2, "VIBE", "QBfff", "TimeUS,IMU,VibeX,VibeY,VibeZ")
                .format(3, "EV", "QB", "TimeUS,Id")
                .record(2, 1L, (byte) 0, 1f, 3f, 2f).record(2, 1L, (byte) 1, 9f, 9f, 9f)
                .record(3, 5L, (byte) 10).record(1, 6L, 0f);
        Telemetry telemetry = log.parse(directory);
        assertEquals(5, telemetry.getStartTimeUs(), "as in older versions, which did not read VIBE");
        assertEquals(1, telemetry.armed.size());
        assertEquals(List.of(new TimedValue<>(1L, 3f)), telemetry.vibration.getBuffer());
    }

    @Test
    void readsAMissionThatChanges(@TempDir Path directory) throws Exception {
        Log log = attitudeLog().format(2, "CMD", "QHHHLL", "TimeUS,CTot,CNum,CId,Lat,Lng").record(1, 1L, 0f);
        command(log, 5, 0, 16, 100_000_000);
        command(log, 5, 1, 22, 110_000_000);
        command(log, 5, 2, 16, 120_000_000);
        command(log, 5, 3, 178, 130_000_000); // a change of speed
        command(log, 5, 4, 21, 140_000_000);
        command(log, 5, 2, 16, 120_000_000); // written again when it starts
        assertEquals(List.of(new Waypoint(1, 11, 10), new Waypoint(2, 12, 10), new Waypoint(4, 14, 10)),
                log.parse(directory).getWaypoints());

        command(log, 4, 1, 16, 150_000_000);
        command(log, 4, 2, 16, 0);
        log.record(2, 9L, (short) 4, (short) 2, (short) 16, 0, 0);
        assertEquals(List.of(new Waypoint(1, 15, 10)), log.parse(directory).getWaypoints());
    }

    private static void command(Log log, int total, int number, int id, int latitude) {
        log.record(2, 2L, (short) total, (short) number, (short) id, latitude, 100_000_000);
    }

    @Test
    void readsReversedAndMovedChannels(@TempDir Path directory) throws Exception {
        Log log = attitudeLog().format(2, "RCIN", "QHHHHH", "TimeUS,C1,C2,C3,C4,C5")
                .format(3, "PARM", "QNf", "TimeUS,Name,Value")
                .record(1, 1L, 0f);
        for (short pulse : new short[]{0, 1700}) {
            log.record(2, 2L + pulse, pulse, (short) 1500, (short) 1900, (short) 1100, (short) 1200);
        }
        Telemetry usual = log.parse(directory);
        assertTrue(Double.isNaN(usual.stickRoll.sample(2)), "no signal yet");
        assertEquals(0.5, usual.stickRoll.latest(), 1e-6);
        assertEquals(1, usual.stickThrottle.latest());
        assertEquals(-1, usual.stickYaw.latest());

        parameter(log, "RC1_REVERSED", 1);
        parameter(log, "RC1_TRIM", 1600);
        parameter(log, "RCMAP_YAW", 5);
        Telemetry changed = log.parse(directory);
        assertEquals(-1 / 3f, changed.stickRoll.latest(), 1e-6);
        assertEquals(-0.75, changed.stickYaw.latest(), 1e-6);
        assertEquals("Yaw", changed.rcChannels.name(5));
    }

    private static void parameter(Log log, String name, float value) {
        log.record(3, 3L, Log.text(name, 16), value);
    }

    @Test
    void keepsMessagesUntilShortlyAfterDisarming(@TempDir Path directory) throws Exception {
        Log log = attitudeLog().format(2, "MSG", "QBBZ", "TimeUS,ID,Seq,Message").format(3, "EV", "QB", "TimeUS,Id")
                .record(1, 1_000_000L, 0f);
        message(log, 2, 0, "Ready");
        message(log, 21, 0, "Landed");
        assertEquals("Ready", log.parse(directory).message.sample(3_000_000), "never armed");

        Log flight = attitudeLog().format(2, "MSG", "QBBZ", "TimeUS,ID,Seq,Message").format(3, "EV", "QB", "TimeUS,Id")
                .record(1, 1_000_000L, 0f);
        message(flight, 2, 0, "Ready");
        flight.record(3, 3_000_000L, (byte) 10);
        message(flight, 4, 0, "A long");
        message(flight, 5, 1, " text");
        message(flight, 6, 0, "Next");
        flight.record(3, 20_000_000L, (byte) 11);
        message(flight, 21, 0, "Landed");
        message(flight, 40, 0, "Too late");
        assertEquals(List.of(new TimedValue<>(1_000_000L, ""), new TimedValue<>(4_000_000L, "A long text"),
                new TimedValue<>(6_000_000L, "Next"), new TimedValue<>(11_000_000L, ""),
                new TimedValue<>(21_000_000L, "Landed"), new TimedValue<>(26_000_000L, "")),
                flight.parse(directory).message.getBuffer());
    }

    private static void message(Log log, long seconds, int part, String text) {
        log.record(2, seconds * 1_000_000, (byte) 1, (byte) part, Log.text(text, 64));
    }

    @Test
    void rejectsFilesThatAreNotLogs(@TempDir Path directory) throws Exception {
        Path file = Files.writeString(directory.resolve("bad.bin"), "not a dataflash log");
        assertThrows(ParserException.class, () -> new BinParser().parse(file));
    }

    @Test
    void readsClimbRateInCentimetresAndInMetres(@TempDir Path directory) throws Exception {
        assertEquals(2f, new Log().format(1, "CTUN", "Qh", "TimeUS,CRt")
                .record(1, 0L, (short) 200).parse(directory).climbRate.latest());
        assertEquals(2f, new Log().format(1, "CTUN", "Qf", "TimeUS,CRt")
                .record(1, 0L, 2f).parse(directory).climbRate.latest());
    }

    @Test
    void readsTheThrottleOfPlanesAndCopters(@TempDir Path directory) throws Exception {
        assertEquals(60f, new Log().format(1, "CTUN", "Qff", "TimeUS,ThO,CRt")
                .record(1, 0L, 60f, 0f).parse(directory).throttle.latest());
        assertEquals(60f, new Log().format(1, "CTUN", "Qfff", "TimeUS,ThI,ThO,CRt")
                .record(1, 0L, 0.5f, 0.6f, 0f).parse(directory).throttle.latest(), 1e-4);
    }

    @Test
    void ignoresAnUnknownBatteryPercentage(@TempDir Path directory) throws Exception {
        Telemetry unknown = battery((byte) 255).parse(directory);
        assertTrue(unknown.hasCapability(BATTERY_VOLTAGE));
        assertFalse(unknown.hasCapability(BATTERY_REMAINING));
        assertEquals(80, battery((byte) 80).parse(directory).batteryRemaining.latest());
    }

    private static Log battery(byte percent) {
        return new Log().format(1, "BAT", "QfB", "TimeUS,Volt,RemPct").record(1, 0L, 12f, percent);
    }

    @Test
    void usesTheHomeOfTheFlight(@TempDir Path directory) throws Exception {
        Log log = new Log().format(1, "ORGN", "QBLLe", "TimeUS,Type,Lat,Lng,Alt").format(2, "EV", "QB", "TimeUS,Id")
                .record(1, 0L, (byte) 0, 100_000_000, 0, 0);
        assertEquals(10, log.parse(directory).getHome().latitudeDegrees(), 1e-7, "EKF origin without a home");

        log.record(1, 1L, (byte) 1, 200_000_000, 0, 0)
                .record(2, 2L, (byte) 10)
                .record(1, 3L, (byte) 1, 300_000_000, 0, 0)
                .record(1, 4L, (byte) 0, 400_000_000, 0, 0)
                .record(2, 5L, (byte) 11)
                .record(1, 6L, (byte) 1, 500_000_000, 0, 0);
        assertEquals(30, log.parse(directory).getHome().latitudeDegrees(), 1e-7);
    }

    @Test
    void prefersTheReceiverToTheTelemetryRadio(@TempDir Path directory) throws Exception {
        Log log = new Log().format(1, "RAD", "QB", "TimeUS,RSSI").format(2, "RSSI", "Qf", "TimeUS,RXRSSI")
                .record(1, 0L, (byte) 127);
        assertEquals(List.of(50), values(log.parse(directory)));

        log.record(2, 1L, 0.95f).record(1, 2L, (byte) 127).record(2, 3L, 0.9f);
        assertEquals(List.of(95, 90), values(log.parse(directory)));
    }

    private static List<Integer> values(Telemetry telemetry) {
        return telemetry.rssi.getBuffer().stream().map(TimedValue::value).toList();
    }

    @Test
    void ignoresADamagedRecord(@TempDir Path directory) throws Exception {
        Log log = attitudeLog();
        for (long second = 1; second <= 10; second++) {
            log.record(1, second * 1_000_000, 1f);
            if (second == 5) {
                log.bytes(0xA3, 0x95, 1, 0, 0); // the rest is missing, so the time runs into the next record
            }
        }
        Telemetry telemetry = log.parse(directory);

        assertEquals(1_000_000, telemetry.getStartTimeUs());
        assertEquals(9, telemetry.getDurationSeconds(), 1e-6);
        assertEquals(10, telemetry.roll.size());
    }

    @Test
    void continuesAfterAnUnknownRecordType(@TempDir Path directory) throws Exception {
        Log log = attitudeLog().format(2, "NEW", "Q?", "TimeUS,Value");
        log.record(1, 1L, 1f).record(2, 2L, (byte) 7).record(1, 3L, 2f).record(1, 4L, 3f);

        assertEquals(3, log.parse(directory).roll.size());
    }

    @Test
    void rejectsLogsWithoutFlightData(@TempDir Path directory) {
        Log log = new Log().format(1, "ATT", "If", "TimeMS,Roll").record(1, 5, 1f);

        assertThrows(ParserException.class, () -> log.parse(directory));
    }

    private static Log attitudeLog() {
        return new Log().format(1, "ATT", "Qf", "TimeUS,Roll");
    }

    /** Writes a dataflash log. Each value is written with the size of its Java type. */
    private static class Log {
        private final ByteArrayOutputStream out = new ByteArrayOutputStream();

        Log format(int type, String name, String format, String columns) {
            return record(128, (byte) type, (byte) 0, text(name, 4), text(format, 16), text(columns, 64));
        }

        Log record(int type, Object... values) {
            ByteBuffer buffer = ByteBuffer.allocate(255).order(ByteOrder.LITTLE_ENDIAN);
            buffer.put((byte) 0xA3).put((byte) 0x95).put((byte) type);
            for (Object value : values) {
                switch (value) {
                    case Byte v -> buffer.put(v);
                    case Short v -> buffer.putShort(v);
                    case Integer v -> buffer.putInt(v);
                    case Long v -> buffer.putLong(v);
                    case Float v -> buffer.putFloat(v);
                    case byte[] v -> buffer.put(v);
                    default -> throw new IllegalArgumentException("Unsupported value " + value);
                }
            }
            out.write(buffer.array(), 0, buffer.position());
            return this;
        }

        void bytes(int... values) {
            for (int value : values) {
                out.write(value);
            }
        }

        Telemetry parse(Path directory) throws Exception {
            return new BinParser().parse(Files.write(directory.resolve("test.bin"), out.toByteArray()));
        }

        private static byte[] text(String value, int length) {
            return Arrays.copyOf(value.getBytes(StandardCharsets.US_ASCII), length);
        }
    }
}
