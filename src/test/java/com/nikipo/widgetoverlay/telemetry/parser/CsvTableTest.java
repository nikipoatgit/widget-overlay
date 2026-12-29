package com.nikipo.widgetoverlay.telemetry.parser;

import com.nikipo.widgetoverlay.telemetry.parser.CsvMapping.Column;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class CsvTableTest {

    @TempDir
    Path tempDir;

    private CsvTable read(String csv) throws Exception {
        return CsvTable.read(Files.writeString(tempDir.resolve("test.csv"), csv));
    }

    /** The guesses as "column unit", to compare them at once. */
    private Map<CsvField, String> guesses(String csv) throws Exception {
        Map<CsvField, String> guesses = new TreeMap<>();
        read(csv).suggest().columns().forEach((field, column) -> guesses.put(field,
                column.unit() == null ? column.name() : column.name() + " " + column.unit()));
        return guesses;
    }

    @Test
    void namesUnnamedAndRepeatedColumns() throws Exception {
        assertEquals(List.of("time", "Alt", "Column 3", "Alt (2)", "Alt (3)"),
                read("time,Alt,,Alt,Alt\n0\n").columns());
    }

    @Test
    void guessesTheColumnsOfAirdata() throws Exception {
        assertEquals(Map.of(
                CsvField.TIME, "time(millisecond) ms",
                CsvField.LATITUDE, "latitude °",
                CsvField.LONGITUDE, "longitude °",
                CsvField.RELATIVE_ALTITUDE, "height_above_takeoff(feet) ft",
                CsvField.ALTITUDE, "altitude_above_seaLevel(feet) ft",
                CsvField.GROUND_SPEED, "speed(mph) mph",
                CsvField.SATELLITES, "satellites",
                CsvField.BATTERY_VOLTAGE, "voltage(v) V",
                CsvField.HEADING, "compass_heading(degrees) °",
                CsvField.BATTERY_REMAINING, "battery_percent %"),
                guesses("""
                        time(millisecond),datetime(utc),latitude,longitude,height_above_takeoff(feet),\
                        altitude_above_seaLevel(feet),speed(mph),distance(feet),satellites,voltage(v),max_altitude(feet),\
                         zSpeed(mph),compass_heading(degrees),gimbal_pitch(degrees),battery_percent,altitude(feet)
                        0,2026-05-31 14:05:09,51.2,4.1,0,33.1,0.5,0,14,15.2,0,0,271.2,-10,98,0
                        """));
    }

    @Test
    void guessesTheColumnsOfLitchi() throws Exception {
        assertEquals(Map.of(
                CsvField.TIME, "time(millisecond) ms",
                CsvField.LATITUDE, "latitude °",
                CsvField.LONGITUDE, "longitude °",
                CsvField.ALTITUDE, "altitude(feet) ft",
                CsvField.GROUND_SPEED, "speed(mph) mph",
                CsvField.PITCH, "pitch(deg) °",
                CsvField.HEADING, "yaw(deg) °",
                CsvField.BATTERY_REMAINING, "power(%) %"), guesses("""
                        latitude,longitude,altitude(feet),ascent(feet),speed(mph),max_speed(mph),time(millisecond),\
                        datetime(utc),datetime(local),home_latitude,velocityX(mps),pitch(deg),yaw(deg),power(%),pitchRaw
                        51.2,4.1,33,0,5,5,100,2026-05-31 14:05:09,2026-05-31 16:05:09,51.2,1,2,3,98,20
                        """));
    }

    @Test
    void guessesTheColumnsOfEdgeTx() throws Exception {
        assertEquals(Map.ofEntries(
                Map.entry(CsvField.TIME, "Time Date and time"),
                Map.entry(CsvField.RSSI, "RQly(%) %"),
                Map.entry(CsvField.BATTERY_VOLTAGE, "RxBt(V) V"),
                Map.entry(CsvField.BATTERY_CURRENT, "Curr(A) A"),
                Map.entry(CsvField.BATTERY_REMAINING, "Bat%(%) %"),
                Map.entry(CsvField.BATTERY_USED, "Capa(mAh) mAh"),
                Map.entry(CsvField.PITCH, "Ptch(rad) rad"),
                Map.entry(CsvField.ROLL, "Roll(rad) rad"),
                Map.entry(CsvField.HEADING, "Hdg(@) °"),
                Map.entry(CsvField.FLIGHT_MODE, "FM"),
                Map.entry(CsvField.GROUND_SPEED, "GSpd(kmh) km/h"),
                Map.entry(CsvField.ALTITUDE, "Alt(m) m"),
                Map.entry(CsvField.VERTICAL_SPEED, "VSpd(m/s) m/s"),
                Map.entry(CsvField.SATELLITES, "Sats")),
                guesses("""
                        Date,Time,1RSS(dB),RQly(%),RSSI(dB),RxBt(V),Curr(A),Capa(mAh),Bat%(%),Ptch(rad),Roll(rad),Yaw(rad),\
                        FM,GPS,GSpd(kmh),Hdg(@),Alt(m),VSpd(m/s),Sats,Thr
                        2026-05-31,12:34:56.789,-50,100,70,16.1,3,20,97,0.1,0.2,1.5,ACRO,51.2 4.1,36,90,120,0.5,14,-1024
                        """));
    }

    @Test
    void guessesTheColumnsOfGroundStations() throws Exception {
        Map<CsvField, String> missionPlanner = guesses("""
                time_boot_ms,groundspeed,airspeed,climbrate,battery_voltage,battery_remaining,satcount,wind_vel,lng
                100,1,2,3,4,5,6,7,8
                """);
        assertEquals("time_boot_ms ms", missionPlanner.get(CsvField.TIME));
        assertEquals("satcount", missionPlanner.get(CsvField.SATELLITES));
        assertEquals("wind_vel m/s", missionPlanner.get(CsvField.WIND_SPEED));
        assertEquals(9, missionPlanner.size());

        Map<CsvField, String> qGroundControl = guesses("""
                Timestamp,altitudeRelative,altitudeAMSL,gps.lat,gps.lon
                2026-05-31 14:05:09.123,1,2,3,4
                """);
        assertEquals("Timestamp Date and time", qGroundControl.get(CsvField.TIME));
        assertEquals("altitudeRelative m", qGroundControl.get(CsvField.RELATIVE_ALTITUDE));
        assertEquals("gps.lat °", qGroundControl.get(CsvField.LATITUDE));
        assertEquals(5, qGroundControl.size());
    }

    @Test
    void takesTheUnitFromTheName() throws Exception {
        assertEquals("speed_kmh km/h", guesses("speed_kmh\n1\n").get(CsvField.GROUND_SPEED));
        assertEquals("speed_ms m/s", guesses("speed_ms\n1\n").get(CsvField.GROUND_SPEED));
        assertEquals("time_ms ms", guesses("time_ms\n1\n").get(CsvField.TIME));
        assertEquals("time (µs) µs", guesses("time (µs)\n1\n").get(CsvField.TIME));
        assertEquals("Alt [ft] ft", guesses("Alt [ft]\n1\n").get(CsvField.ALTITUDE));
        assertEquals("lat_e7 ° x 10^7", guesses("lat_e7\n1\n").get(CsvField.LATITUDE));
        assertEquals("RSSI (0-1) 0 to 1", guesses("RSSI (0-1)\n1\n").get(CsvField.RSSI));
        assertEquals("rssi %", guesses("rssi\n1\n").get(CsvField.RSSI));
        assertEquals(Map.of(), guesses("RSSI (0-100),Alt (km),roll (°/s),home_lat\n1,1,1,1\n"));
    }

    @Test
    void tellsTimesSince1970ApartBySize() throws Exception {
        assertEquals("time s", guesses("time\n1780236309\n").get(CsvField.TIME));
        assertEquals("time ms", guesses("time\n1780236309000\n").get(CsvField.TIME));
        assertEquals("time µs", guesses("time\n1780236309000000\n").get(CsvField.TIME));
        assertEquals("time ns", guesses("time\n1780236309000000000\n").get(CsvField.TIME));
        assertEquals("time s", guesses("time\n86400\n").get(CsvField.TIME));
    }

    @Test
    void tellsUnitsThatTheNameDoesNotGiveByTheValue() throws Exception {
        assertEquals(Map.of(CsvField.LATITUDE, "lat ° x 10^7", CsvField.LONGITUDE, "lon °",
                CsvField.BATTERY_REMAINING, "remaining 0 to 1", CsvField.RSSI, "rssi %"),
                guesses("lat,lon,remaining,rssi\n0,0,0,0\n-338000000,-179.5,0.87,1\n"));
    }

    @Test
    void suggestsTheUnitOfAColumnThatTheUserChose() throws Exception {
        CsvTable table = read("""
                height_above_ground(feet),zSpeed (mph),speedkmh,vx [m/s],gamma,clock,stamp_ms,load
                1,1,1,1,1,14:05:09,1,1
                """);

        assertEquals(CsvUnit.FEET, table.suggestUnit(CsvField.RELATIVE_ALTITUDE, "height_above_ground(feet)"));
        assertEquals(CsvUnit.MILES_PER_HOUR, table.suggestUnit(CsvField.VERTICAL_SPEED, "zSpeed (mph)"));
        assertEquals(CsvUnit.KILOMETERS_PER_HOUR, table.suggestUnit(CsvField.AIR_SPEED, "speedkmh"));
        assertEquals(CsvUnit.METERS_PER_SECOND, table.suggestUnit(CsvField.GROUND_SPEED, "vx [m/s]"));
        assertEquals(CsvUnit.AMPERES, table.suggestUnit(CsvField.BATTERY_CURRENT, "gamma"), "not mA");
        assertEquals(CsvUnit.DATE_TIME, table.suggestUnit(CsvField.TIME, "clock"));
        assertEquals(CsvUnit.MILLISECONDS, table.suggestUnit(CsvField.TIME, "stamp_ms"));
        assertNull(table.suggestUnit(CsvField.SATELLITES, "load"));
    }

    @Test
    void doesNotGuessAColumnThatCannotBeRead() throws Exception {
        assertEquals(Map.of(CsvField.TIME, "time s", CsvField.PITCH, "pitch °"),
                guesses("time,fix_type,pitch\n0,no fix,\n"), "an empty column may have values later");
    }

    @Test
    void showsAValueInTheUnitOfTheApp() throws Exception {
        CsvTable table = read("""
                t,feet,mode,armed,lat,empty,ratio
                0,0.0,AUTO,1,51.2,,0.5
                1,164.042,LOITER,0,51.3,,0.6
                """);

        assertEquals("50.0 m", table.example(CsvField.ALTITUDE, new Column("feet", CsvUnit.FEET)));
        assertEquals("1.0 s", table.example(CsvField.TIME, new Column("t", CsvUnit.SECONDS)), "0 says nothing");
        assertEquals("AUTO", table.example(CsvField.FLIGHT_MODE, new Column("mode", null)));
        assertEquals("Armed", table.example(CsvField.ARMED, new Column("armed", null)));
        assertEquals("51.200000°", table.example(CsvField.LATITUDE, new Column("lat", CsvUnit.DEGREES)));
        assertEquals("50%", table.example(CsvField.RSSI, new Column("ratio", CsvUnit.FRACTION)));
        assertEquals("No value", table.example(CsvField.ROLL, new Column("empty", CsvUnit.DEGREES)));
        assertNull(table.example(CsvField.TIME, new Column("empty", CsvUnit.SECONDS)));
        assertNull(table.example(CsvField.ROLL, new Column("mode", CsvUnit.DEGREES)));
        assertNull(table.example(CsvField.ROLL, new Column("missing", CsvUnit.DEGREES)));
    }

    @Test
    void showsReadableMoments() throws Exception {
        CsvTable table = read("ms;date;time\n1780236309000;2026-05-31T14:05:09Z;14:05:09,5\n");

        assertEquals("2026-05-31 14:05:09", table.example(CsvField.TIME, new Column("ms", CsvUnit.MILLISECONDS)));
        assertEquals("2026-05-31 14:05:09", table.example(CsvField.TIME, new Column("date", CsvUnit.DATE_TIME)));
        assertEquals("14:05:09", table.example(CsvField.TIME, new Column("time", CsvUnit.DATE_TIME)));
        assertNull(table.example(CsvField.TIME, new Column("ms", CsvUnit.DATE_TIME)));
    }

    @Test
    void readsTheThrottleAndWhatTheBatteryGave() throws Exception {
        CsvTable table = read("time,Throttle (%),Capa(mAh),Power (W)\n1,45,320,120\n");
        assertEquals("45%", table.example(CsvField.THROTTLE, new Column("Throttle (%)", CsvUnit.PERCENT)));
        assertEquals("320.0 mAh",
                table.example(CsvField.BATTERY_USED, new Column("Capa(mAh)", CsvUnit.MILLIAMPERE_HOURS)));
        assertEquals("320000.0 mAh",
                table.example(CsvField.BATTERY_USED, new Column("Capa(mAh)", CsvUnit.AMPERE_HOURS)));
        CsvMapping mapping = table.suggest();
        assertEquals(CsvUnit.MILLIAMPERE_HOURS, mapping.get(CsvField.BATTERY_USED).unit());
        assertEquals("Power (W)", mapping.get(CsvField.BATTERY_POWER).name());
        assertEquals("Throttle (%)", mapping.get(CsvField.THROTTLE).name());
    }

    @Test
    void newFieldsTakeNoColumnFromOlderOnes() {
        assertNull(CsvGuess.of("Thr"), "the stick in logs of EdgeTX, from -1024 to 1024");
        for (CsvField field : CsvField.values()) {
            for (String name : field.names()) {
                assertEquals(field, CsvGuess.of(name).field(), name);
                for (CsvUnit unit : field.units()) {
                    for (String spelling : unit.spellings()) {
                        assertEquals(field, CsvGuess.of(name + "_" + spelling).field(), name + "_" + spelling);
                    }
                }
            }
        }
    }
}
