package com.nikipo.ardupilotoverlay.telemetry.parser;

import com.nikipo.ardupilotoverlay.telemetry.Telemetry;
import com.nikipo.ardupilotoverlay.telemetry.TimedValue;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.List;

import static com.nikipo.ardupilotoverlay.telemetry.TelemetryCapability.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Checks the parser against a real ArduPlane log. */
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
        assertEquals(19.5208441, telemetry.getHome().latitudeDegrees(), 1e-7);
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
    void readsOnlyTheFirstOfSeveralBatteries() {
        assertEquals(930, telemetry.batteryVoltage.size());
    }

    @Test
    void knowsWhenTheLogStartsAndWhatHappened() {
        assertEquals(438077661L, telemetry.getStartTimeUs());
        assertEquals(474.7, telemetry.getDurationSeconds(), 0.5);
        assertEquals(List.of("Log start", "Mode FBWA", "Armed", "Mode RTL", "Mode FBWA"),
                telemetry.getEvents().stream().map(TimedValue::value).toList());
    }

    @Test
    void rejectsFilesThatAreNotLogs(@TempDir Path directory) throws Exception {
        Path file = Files.writeString(directory.resolve("bad.bin"), "not a dataflash log");
        assertThrows(ParserException.class, () -> new BinParser().parse(file));
    }
}
