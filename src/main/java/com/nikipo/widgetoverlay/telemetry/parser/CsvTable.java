package com.nikipo.widgetoverlay.telemetry.parser;

import com.nikipo.widgetoverlay.telemetry.parser.CsvMapping.Column;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/** The columns of a CSV file and an example value of each, to match them to the values of the app. */
public final class CsvTable {

    /** Enough to find a value in columns that start late, and still fast. */
    private static final int ROWS = 1000;
    private static final Pattern ZERO = Pattern.compile("-?0+([.,]0*)?");
    /** The year 2001 in microseconds since 1970. Smaller times count from the start of the log or of the day. */
    private static final long FIRST_DATE_US = 1_000_000_000_000_000L;
    private static final DateTimeFormatter DATE_TIME =
            DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss", Locale.ROOT).withZone(ZoneOffset.UTC);
    private static final DateTimeFormatter TIME_OF_DAY = DateTimeFormatter.ofPattern("HH:mm:ss", Locale.ROOT);

    private final List<String> header;
    private final List<String> columns;
    /** The first value of each column that is not zero, because 0 looks the same in every unit. */
    private final String[] values;
    private final boolean decimalComma;

    private CsvTable(CsvReader reader) throws ParserException {
        header = reader.header();
        columns = List.copyOf(reader.columns());
        decimalComma = reader.hasDecimalComma();
        values = new String[columns.size()];
        if (!reader.next()) {
            throw new ParserException("The file has no rows below the names of the columns.");
        }
        for (int row = 0; row == 0 || row < ROWS && reader.next(); row++) {
            for (int i = 0; i < values.length; i++) {
                if ((values[i] == null || ZERO.matcher(values[i]).matches()) && reader.value(i) != null) {
                    values[i] = reader.value(i);
                }
            }
        }
    }

    /** Reads only the beginning of the file. */
    public static CsvTable read(Path file) throws IOException, ParserException {
        try (CsvReader reader = new CsvReader(file)) {
            return new CsvTable(reader);
        }
    }

    /** A different name for each column, in the order of the file. */
    public List<String> columns() {
        return columns;
    }

    /** The best guess. Values without a column that fits are left out. */
    public CsvMapping suggest() {
        CsvMapping mapping = new CsvMapping();
        Map<CsvField, Integer> ranks = new EnumMap<>(CsvField.class);
        for (int i = 0; i < columns.size(); i++) {
            CsvGuess guess = CsvGuess.of(header.get(i));
            if (guess == null) {
                continue;
            }
            CsvField field = guess.field();
            Column column = new Column(columns.get(i), chooseUnit(field, guess.unit(), values[i]));
            // Version 1.0 used the last one of several columns with the same name.
            boolean better = guess.rank() <= ranks.getOrDefault(field, Integer.MAX_VALUE);
            if (better && example(field, column) != null) {
                mapping.set(field, column);
                ranks.put(field, guess.rank());
            }
        }
        return mapping;
    }

    /** The best guess for a column that the user chose. Null if the field has no unit. */
    public CsvUnit suggestUnit(CsvField field, String column) {
        int index = columns.indexOf(column);
        return chooseUnit(field, CsvGuess.unitIn(header.get(index), field), values[index]);
    }

    private CsvUnit chooseUnit(CsvField field, CsvUnit unitInName, String value) {
        if (field == CsvField.TIME) {
            return timeUnit(unitInName, value);
        }
        if (unitInName != null || field.units().isEmpty()) {
            return unitInName;
        }
        CsvUnit unit = field.units().getFirst();
        if (value != null && convert(field, unit, value) instanceof Double number) {
            if (unit == CsvUnit.PERCENT && number > 0 && number < 1) {
                return CsvUnit.FRACTION;
            }
            if (field.units().contains(CsvUnit.DEGREES_E7) && Math.abs(number) > 180) {
                return CsvUnit.DEGREES_E7;
            }
        }
        return unit;
    }

    private CsvUnit timeUnit(CsvUnit unitInName, String value) {
        if (value != null && convert(CsvField.TIME, CsvUnit.DATE_TIME, value) != null) {
            return CsvUnit.DATE_TIME;
        }
        if (unitInName != null) {
            return unitInName;
        }
        // Times since 1970 are so large that their size tells the unit.
        for (CsvUnit unit : List.of(CsvUnit.NANOSECONDS, CsvUnit.MICROSECONDS, CsvUnit.MILLISECONDS)) {
            if (value != null && convert(CsvField.TIME, unit, value) instanceof Long timeUs
                    && timeUs >= FIRST_DATE_US / 10) {
                return unit;
            }
        }
        return CsvUnit.SECONDS;
    }

    /**
     * A value of the column as the app understands it, such as "50.0 m". "No value" if the column is empty
     * at the beginning of the file, and null if it cannot be read as this field in this unit.
     */
    public String example(CsvField field, Column column) {
        int index = columns.indexOf(column.name());
        if (index < 0) {
            return null;
        }
        String text = values[index];
        if (text == null) {
            // Without a time there is nothing to show at all.
            return field == CsvField.TIME ? null : "No value";
        }
        Object value = convert(field, column.unit(), text);
        return value == null ? null : describe(field, column.unit(), value);
    }

    /** Null if the text cannot be read. */
    private Object convert(CsvField field, CsvUnit unit, String text) {
        try {
            return new CsvConverter(decimalComma).convert(field, unit, text);
        } catch (ParserException e) {
            return null;
        }
    }

    private static String describe(CsvField field, CsvUnit unit, Object value) {
        return switch (field) {
            case TIME -> describeTime(unit, (Long) value);
            case LATITUDE, LONGITUDE -> String.format(Locale.ROOT, "%.6f°", (Double) value);
            case ROLL, PITCH, HEADING, WIND_DIRECTION -> String.format(Locale.ROOT, "%.1f°", (Double) value);
            case BATTERY_REMAINING, RSSI, THROTTLE -> Math.round((Double) value) + "%";
            case SATELLITES, GPS_FIX -> String.valueOf(Math.round((Double) value));
            case ARMED -> (Boolean) value ? "Armed" : "Disarmed";
            case FLIGHT_MODE -> (String) value;
            default -> String.format(Locale.ROOT, "%.1f %s", (Double) value, field.units().getFirst());
        };
    }

    private static String describeTime(CsvUnit unit, long timeUs) {
        if (timeUs >= FIRST_DATE_US) {
            return DATE_TIME.format(Instant.ofEpochSecond(timeUs / 1_000_000));
        }
        return unit == CsvUnit.DATE_TIME ? TIME_OF_DAY.format(LocalTime.ofSecondOfDay(
                Math.floorMod(timeUs / 1_000_000, 24 * 3600L))) : String.format(Locale.ROOT, "%.1f s", timeUs / 1e6);
    }
}
