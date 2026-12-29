package com.nikipo.widgetoverlay.telemetry.parser;

import com.nikipo.widgetoverlay.telemetry.Telemetry;
import com.nikipo.widgetoverlay.telemetry.TelemetryCapability;
import com.nikipo.widgetoverlay.telemetry.parser.CsvMapping.Column;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;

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

        Telemetry telemetry = new CsvParser(null).parse(file);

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
        return new CsvParser(null).parse(Files.writeString(tempDir.resolve("test.csv"), csv));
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
    void treatsNanAndSimilarTextsAsEmptyCells() throws Exception {
        Telemetry telemetry = parse("""
                time,roll,lat,lon,satellites
                0,1,51.2,4.1,12
                1,nan,NaN,N/A,None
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

    @Test
    void readsOtherSeparatorsAndDecimalCommas() throws Exception {
        Telemetry telemetry = parse("time;roll;Mode\n0,5;-1,25;\"AUTO;1\"\n");

        assertEquals(500_000, telemetry.getStartTimeUs());
        assertEquals(-1.25f, telemetry.roll.latest());
        assertEquals("AUTO;1", telemetry.flightMode.latest());
        assertEquals(1.5f, parse("time\troll\n0\t1.5\n").roll.latest());
        assertEquals(1.5f, parse("time,\"a;b;c\",roll\n0,x,1.5\n").roll.latest(), "separators in quotes");
    }

    @Test
    void readsFilesWithAByteOrderMarkOrLatin1Text() throws Exception {
        assertEquals(1, parse("\uFEFFtime,roll\n0,1\n").roll.latest());

        Path file = Files.write(tempDir.resolve("latin.csv"),
                "time,Roll (°),Mode\n0,1,Höhe\n".getBytes(StandardCharsets.ISO_8859_1));
        assertEquals("Höhe", new CsvParser(null).parse(file).flightMode.latest());

        byte[] damaged = "time,roll,Mode\n0,1,A?B\n".getBytes(StandardCharsets.UTF_8);
        damaged[damaged.length - 3] = (byte) 0xB0;
        assertEquals(1, new CsvParser(null).parse(Files.write(file, damaged)).roll.latest());
    }

    @Test
    void readsTheMappedColumnsInTheirUnits() throws Exception {
        CsvMapping mapping = new CsvMapping();
        mapping.set(CsvField.TIME, new Column("t", CsvUnit.MILLISECONDS));
        mapping.set(CsvField.ALTITUDE, new Column("Alt (2)", CsvUnit.FEET));
        mapping.set(CsvField.GROUND_SPEED, new Column("Column 4", CsvUnit.KILOMETERS_PER_HOUR));
        mapping.set(CsvField.RSSI, new Column("signal", CsvUnit.FRACTION));
        mapping.set(CsvField.LATITUDE, new Column("y", CsvUnit.DEGREES_E7));
        mapping.set(CsvField.ROLL, new Column("bank", CsvUnit.RADIANS));
        mapping.set(CsvField.SATELLITES, new Column("n", null));
        Path file = Files.writeString(tempDir.resolve("mapped.csv"), """
                t,Alt,Alt,,signal,y,bank,n,roll
                1500,1,100,36,0.87,512000000,3.14159265,9,77
                """);

        Telemetry telemetry = new CsvParser(mapping).parse(file);

        assertEquals(1_500_000, telemetry.getStartTimeUs());
        assertEquals(30.48f, telemetry.altitude.latest());
        assertEquals(10f, telemetry.groundSpeed.latest());
        assertEquals(87, telemetry.rssi.latest());
        assertEquals(51.2, telemetry.latitude.latest(), 1e-9);
        assertEquals(180, telemetry.roll.latest(), 1e-4);
        assertEquals(9, telemetry.satellites.latest());
    }

    @Test
    void readsDatesWithOffsetsAndFractions() throws Exception {
        for (String moment : new String[]{"2026-05-31 14:05:09.5", "2026-05-31T14:05:09.500Z",
                "2026/5/31 16:05:09.5+02:00", "2026-05-31T16:05:09.5 +0200", "2026-05-31T09:05:09.5-05",
                "31.05.2026 14:05:09.5"}) {
            assertEquals(Instant.parse("2026-05-31T14:05:09.500Z").toEpochMilli() * 1000,
                    parse("time,roll\n" + moment + ",1\n").getStartTimeUs(), moment);
        }
    }

    @Test
    void aTimeOfDayContinuesAfterMidnight() throws Exception {
        Telemetry telemetry = parse("""
                Date,Time,Roll
                2026-05-31,23:59:59.250,1
                2026-06-01,00:00:01.250,2
                2026-06-01,00:00:01.200,3
                2026-06-01,00:00:02.250,4
                """);

        assertEquals(3.0, telemetry.getDurationSeconds());
    }

    @Test
    void saysWhichCellCannotBeRead() {
        assertMessage("Row 3, column \"Roll\": \"abc\" is not a number.", "time,Roll\n0,1\n1,abc\n");
        assertMessage("Row 3, column \"armed\": \"maybe\" is not yes or no.", "time,armed\n0,1\n1,maybe\n");
        assertMessage("Row 3, column \"time\": \"noon\" is not a date and time such as 2026-05-31 14:05:09, "
                + "or a time such as 14:05:09.", "time,roll\n14:05:09,1\nnoon,2\n");
        assertMessage("The file is empty: test.csv", "");
        assertMessage("The file has no rows below the names of the columns.", "time,roll\n");
        assertMessage("This is not a CSV file, or it is saved as UTF-16: test.csv. Save it as CSV with UTF-8.",
                "\u00A3\0\1time,roll\n");
        assertMessage("The log ends earlier than it starts. Sort its rows by time, the oldest first.",
                "time,roll\n3,1\n2,2\n1,3\n");
        assertMessage("The file cannot be read after row 2. Check the quotation marks there.",
                "time,roll\n0,1\n1,\"2\n");
    }

    private void assertMessage(String message, String csv) {
        assertEquals(message, assertThrows(ParserException.class, () -> parse(csv)).getMessage());
    }

    @Test
    void namesAMappedColumnThatIsMissing() throws Exception {
        CsvMapping mapping = new CsvMapping();
        mapping.set(CsvField.TIME, new Column("time", CsvUnit.SECONDS));
        mapping.set(CsvField.ALTITUDE, new Column("Alt", CsvUnit.FEET));
        Path file = Files.writeString(tempDir.resolve("changed.csv"), "time,Height\n0,1\n");

        String message = assertThrows(ParserException.class, () -> new CsvParser(mapping).parse(file)).getMessage();
        assertTrue(message.startsWith("The log has no column \"Alt\" for \"Altitude\"."), message);
    }

    @Test
    void prefersTheNamesOfVersion1() throws Exception {
        // Projects saved by that version have no mapping and must keep their values.
        Telemetry telemetry = parse("TimeUS,time,altitude_asl,alt,speed,gps_speed,Roll,roll\n9,1,2,3,4,5,6,7\n");

        assertEquals(9, telemetry.getStartTimeUs());
        assertEquals(3, telemetry.altitude.latest());
        assertEquals(4, telemetry.groundSpeed.latest());
        assertEquals(7, telemetry.roll.latest(), "the last one of the same name");
    }

    @Test
    void newValuesDoNotMoveTheStartOfTheLog() throws Exception {
        Path file = Files.writeString(tempDir.resolve("power.csv"),
                "time,throttle,roll,capacityused(ah),power\n1,40,,0.1,90\n2,50,3,0.2,95\n");
        Telemetry telemetry = new CsvParser(null).parse(file);

        assertEquals(2_000_000, telemetry.getStartTimeUs());
        assertEquals(40f, telemetry.throttle.getBuffer().getFirst().value());
        assertEquals(200f, telemetry.batteryUsed.latest(), 1e-3);
        assertEquals(95f, telemetry.batteryPower.latest());
    }
}
