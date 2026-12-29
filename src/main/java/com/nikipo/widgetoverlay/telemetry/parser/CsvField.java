package com.nikipo.widgetoverlay.telemetry.parser;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** A value that can be read from a CSV file. The names of the constants are saved in projects. */
public enum CsvField {

    TIME("Time", CsvUnit.TIMES, List.of("timeus", "timestampus", "time", "timestamp"),
            "time", "timestamp", "timeboot", "elapsedtime", "flighttime", "datetimeutc", "datetime", "datetimelocal",
            "utctime", "timeutc"),
    ROLL("Roll", CsvUnit.ANGLES, List.of("roll")),
    PITCH("Pitch", CsvUnit.ANGLES, List.of("pitch"), "ptch"),
    HEADING("Heading", CsvUnit.ANGLES, List.of("heading", "yaw"), "compassheading", "heading", "hdg"),
    LATITUDE("Latitude", CsvUnit.COORDINATES, List.of("latitude", "lat"), "gpslat", "gpslatitude"),
    LONGITUDE("Longitude", CsvUnit.COORDINATES, List.of("longitude", "lng", "lon"),
            "long", "gpslon", "gpslng", "gpslongitude"),
    ALTITUDE("Altitude", CsvUnit.LENGTHS, List.of("altitude", "alt"),
            "altitudeabovesealevel", "altitudeamsl", "altitudeasl", "altasl", "altamsl", "gpsaltitude", "gpsalt",
            "galt"),
    RELATIVE_ALTITUDE("Height above home", CsvUnit.LENGTHS, List.of("relativealtitude", "relalt"),
            "heightabovetakeoff", "heightabovehome", "altituderelative", "relativealt", "height"),
    GROUND_SPEED("Ground speed", CsvUnit.SPEEDS, List.of("groundspeed", "speed"),
            "groundspeed", "gpsspeed", "gspd"),
    AIR_SPEED("Airspeed", CsvUnit.SPEEDS, List.of("airspeed"), "aspd"),
    VERTICAL_SPEED("Vertical speed", CsvUnit.SPEEDS, List.of("verticalspeed"), "vspd", "vspeed"),
    CLIMB_RATE("Climb rate", CsvUnit.SPEEDS, List.of("climbrate"), "climb"),
    BATTERY_VOLTAGE("Battery voltage", CsvUnit.VOLTAGES, List.of("batteryvoltage", "voltage", "volt"),
            "batteryvoltage", "voltage", "volts", "vbat", "vfas", "rxbt"),
    BATTERY_CURRENT("Battery current", CsvUnit.CURRENTS, List.of("batterycurrent", "current", "curr"),
            "amperage", "amps"),
    BATTERY_REMAINING("Battery remaining", CsvUnit.PERCENTAGES, List.of("batteryremaining", "remaining", "rempct"),
            "batterypercent", "batpercent", "powerpercent", "batterylevel"),
    SATELLITES("Satellites", List.of(), List.of("satellites", "numsatellites", "nsats"),
            "sats", "satcount", "numsat", "numsats", "satellitecount"),
    GPS_FIX("GPS fix", List.of(), List.of("gpsfix", "gpsstatus", "fix"), "fixtype", "gpsfixtype"),
    RSSI("Signal", CsvUnit.PERCENTAGES, List.of("rssi", "signalstrength"), "rqly", "linkquality"),
    WIND_SPEED("Wind speed", CsvUnit.SPEEDS, List.of("windspeed"), "windvel"),
    WIND_DIRECTION("Wind from", CsvUnit.ANGLES, List.of("winddirection", "winddir")),
    ARMED("Armed", List.of(), List.of("armed")),
    FLIGHT_MODE("Flight mode", List.of(), List.of("flightmode", "mode"), "fm", "flycstate"),
    // "thr" is not here, because EdgeTX writes the position of the stick under that name.
    THROTTLE("Throttle", CsvUnit.PERCENTAGES, List.of(), "throttle"),
    BATTERY_USED("Battery used", CsvUnit.CHARGES, List.of(), "batteryused", "capa", "capacityused", "currtot"),
    BATTERY_POWER("Power", CsvUnit.POWERS, List.of(), "batterypower", "power", "watts");

    private final String label;
    private final List<CsvUnit> units;
    private final List<String> firstNames;
    private final List<String> names;

    /**
     * Names are lower case letters and digits only, the best one first.
     *
     * @param firstNames the names that version 1.0 knew. Projects of that version have no mapping, so these win
     * @param moreNames  names that are used if there is none of the first, followed by the others of the first
     */
    CsvField(String label, List<CsvUnit> units, List<String> firstNames, String... moreNames) {
        this.label = label;
        this.units = units;
        this.firstNames = firstNames;
        Set<String> all = new LinkedHashSet<>(List.of(moreNames));
        all.addAll(firstNames);
        this.names = List.copyOf(all);
    }

    /** The units the column can have, that of the app first. Empty if the value has no unit. */
    public List<CsvUnit> units() {
        return units;
    }

    List<String> firstNames() {
        return firstNames;
    }

    List<String> names() {
        return names;
    }

    @Override
    public String toString() {
        return label;
    }
}
