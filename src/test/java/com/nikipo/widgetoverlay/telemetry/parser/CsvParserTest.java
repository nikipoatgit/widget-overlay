package com.nikipo.widgetoverlay.telemetry.parser;

import com.nikipo.widgetoverlay.telemetry.Telemetry;
import com.nikipo.widgetoverlay.telemetry.TelemetryCapability;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CsvParserTest {

    @TempDir
    Path tempDir;

    @Test
    void parsesCommonTelemetryColumnsAndSeconds() throws IOException, ParserException {
        Path file = tempDir.resolve("flight.csv");
        Files.writeString(file, """
                time,Roll,Lat,Voltage,Armed,Mode
                0,1.5,51.2,12.4,false,MANUAL
                1,3.5,51.4,12.1,true,AUTO
                """);

        Telemetry telemetry = new CsvParser().parse(file);

        assertEquals(2, telemetry.roll.size());
        assertEquals(2.5, telemetry.roll.sample(500_000), 0.0001);
        assertEquals(51.4, telemetry.latitude.latest(), 1e-9);
        assertEquals(12.1, telemetry.batteryVoltage.latest(), 0.0001);
        assertEquals(true, telemetry.armed.latest());
        assertEquals("AUTO", telemetry.flightMode.latest());
        assertTrue(telemetry.hasCapability(TelemetryCapability.ROLL_PITCH));
        assertTrue(telemetry.hasCapability(TelemetryCapability.LATITUDE));
        assertTrue(telemetry.hasCapability(TelemetryCapability.BATTERY_VOLTAGE));
        assertTrue(telemetry.hasCapability(TelemetryCapability.ARMED));
        assertTrue(telemetry.hasCapability(TelemetryCapability.FLIGHT_MODE));
    }

    private Telemetry parse(String csv) throws IOException, ParserException {
        return new CsvParser().parse(Files.writeString(tempDir.resolve("test.csv"), csv));
    }

    @Test
    void timeColumnsEndingInUsAreMicroseconds() throws Exception {
        assertEquals(1500, parse("TimeUS,Roll\n1500,1\n").roll.getBuffer().getFirst().timeUs());
    }

    @Test
    void acceptsAFileWithOnlyOneChannelAndSkipsBlankCells() throws Exception {
        Telemetry telemetry = parse("timestamp,Air Speed\n0,12.5\n1,\n2,13\n");

        assertEquals(2, telemetry.airSpeed.size());
        assertEquals(java.util.EnumSet.of(TelemetryCapability.AIR_SPEED), telemetry.getCapabilities());
    }

    @Test
    void rejectsUnusableFiles() {
        assertThrows(ParserException.class, () -> parse("Roll\n1\n"), "no time column");
        assertThrows(ParserException.class, () -> parse("time,other\n0,1\n"), "no known channel");
        assertThrows(ParserException.class, () -> parse("time,Roll\n0,abc\n"), "bad number");
    }

    @Test
    void acceptsWholeNumbersWrittenWithDecimals() throws Exception {
        Telemetry telemetry = parse("time,satellites,remaining\n0,12.0,87.5\n");

        assertEquals(12, telemetry.satellites.latest());
        assertEquals(88, telemetry.batteryRemaining.latest());
    }

    @Test
    void treatsNanAsAnEmptyCell() throws Exception {
        Telemetry telemetry = parse("""
                time,roll,lat,lon,satellites
                0,1,51.2,4.1,12
                1,nan,NaN,NaN,NaN
                2,3,51.4,4.3,13
                """);

        assertEquals(2, telemetry.roll.size());
        assertEquals(2, telemetry.latitude.size());
        assertEquals(2, telemetry.satellites.size());
        assertTrue(telemetry.getRoute().size() > 1);
        assertTrue(Double.isFinite(telemetry.getRoute().minX()));
        assertTrue(Double.isFinite(telemetry.getRoute().maxX()));
    }

    @Test
    void acceptsColumnsWithoutAName() throws Exception {
        assertEquals(1, parse(",time,roll\n0,0,1\n").roll.latest());
        assertEquals(1, parse("time,roll,,\n0,1,,\n").roll.latest());
    }

    @Test
    void skipsRowsWithoutATime() throws Exception {
        Telemetry telemetry = parse("roll,time\n1,100\n2,NaN\n3,\n4,101\n5\n");

        assertEquals(2, telemetry.roll.size());
        assertEquals(100_000_000, telemetry.getStartTimeUs());
    }

    @Test
    void keepsTheValuesOfAShortRow() throws Exception {
        Telemetry telemetry = parse("time,roll,pitch\n0,1,5\n1,2,6\n2,3\n");

        assertEquals(3, telemetry.roll.size());
        assertEquals(2, telemetry.pitch.size());
    }
}
