package com.nikipo.widgetoverlay.telemetry.parser;

import com.nikipo.widgetoverlay.telemetry.FlightEvents;
import com.nikipo.widgetoverlay.telemetry.Telemetry;
import com.nikipo.widgetoverlay.telemetry.TimedValue;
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
                ARMED, GPS, SATELLITES), telemetry.getCapabilities());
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
