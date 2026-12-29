package com.nikipo.widgetoverlay.telemetry.parser;

import java.util.List;

/** The unit of a column in a CSV file. The names of the constants are saved in projects. */
public enum CsvUnit {

    SECONDS("s", 1_000_000, "s", "sec", "seconds"),
    MILLISECONDS("ms", 1000, "ms", "msec", "millisecond", "milliseconds"),
    MICROSECONDS("µs", 1, "us", "usec", "microseconds"),
    NANOSECONDS("ns", 0.001, "ns", "nsec", "nanoseconds"),
    DATE_TIME("Date and time", 1),

    METERS("m", 1, "m", "meters", "metres"),
    CENTIMETERS("cm", 0.01, "cm"),
    MILLIMETERS("mm", 0.001, "mm"),
    FEET("ft", 0.3048, "ft", "feet"),

    METERS_PER_SECOND("m/s", 1, "ms", "mps"),
    KILOMETERS_PER_HOUR("km/h", 1 / 3.6, "kmh", "kph"),
    MILES_PER_HOUR("mph", 0.44704, "mph"),
    KNOTS("kn", 1852 / 3600.0, "kn", "kt", "kts", "knots"),
    FEET_PER_MINUTE("ft/min", 0.3048 / 60, "ftmin", "fpm"),
    CENTIMETERS_PER_SECOND("cm/s", 0.01, "cms"),

    DEGREES("°", 1, "deg", "degree", "degrees"),
    RADIANS("rad", 180 / Math.PI, "rad", "radians"),
    /** Whole numbers, as MAVLink sends positions. */
    DEGREES_E7("° x 10^7", 1e-7, "e7", "dege7"),

    VOLTS("V", 1, "v", "volts"),
    MILLIVOLTS("mV", 0.001, "mv"),
    AMPERES("A", 1, "a", "amps"),
    MILLIAMPERES("mA", 0.001, "ma"),

    MILLIAMPERE_HOURS("mAh", 1, "mah"),
    AMPERE_HOURS("Ah", 1000, "ah"),
    WATTS("W", 1, "w", "watts"),

    PERCENT("%", 1, "percent", "pct"),
    FRACTION("0 to 1", 100, "0to1");

    static final List<CsvUnit> TIMES = List.of(SECONDS, MILLISECONDS, MICROSECONDS, NANOSECONDS, DATE_TIME);
    static final List<CsvUnit> LENGTHS = List.of(METERS, FEET, CENTIMETERS, MILLIMETERS);
    static final List<CsvUnit> SPEEDS = List.of(METERS_PER_SECOND, KILOMETERS_PER_HOUR, MILES_PER_HOUR, KNOTS,
            FEET_PER_MINUTE, CENTIMETERS_PER_SECOND);
    static final List<CsvUnit> ANGLES = List.of(DEGREES, RADIANS);
    static final List<CsvUnit> COORDINATES = List.of(DEGREES, DEGREES_E7);
    static final List<CsvUnit> VOLTAGES = List.of(VOLTS, MILLIVOLTS);
    static final List<CsvUnit> CURRENTS = List.of(AMPERES, MILLIAMPERES);
    static final List<CsvUnit> CHARGES = List.of(MILLIAMPERE_HOURS, AMPERE_HOURS);
    static final List<CsvUnit> POWERS = List.of(WATTS);
    static final List<CsvUnit> PERCENTAGES = List.of(PERCENT, FRACTION);

    private final String label;
    private final double factor;
    private final List<String> spellings;

    CsvUnit(String label, double factor, String... spellings) {
        this.label = label;
        this.factor = factor;
        this.spellings = List.of(spellings);
    }

    /** Converts to the unit of the app: metric, degrees, percent, and microseconds for a time. */
    double convert(double value) {
        return value * factor;
    }

    /** How the unit is written in the names of columns, see {@link CsvGuess}. */
    List<String> spellings() {
        return spellings;
    }

    @Override
    public String toString() {
        return label;
    }
}
