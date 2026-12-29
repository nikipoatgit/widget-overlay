package com.nikipo.widgetoverlay.telemetry.parser;

import com.nikipo.widgetoverlay.telemetry.Telemetry;
import com.nikipo.widgetoverlay.telemetry.TelemetryCapability;
import com.nikipo.widgetoverlay.telemetry.TimeSeries;
import com.nikipo.widgetoverlay.telemetry.parser.CsvMapping.Column;

import java.io.IOException;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Map;

/** Reads the columns of a CSV file that a {@link CsvMapping} names. */
public class CsvParser implements TelemetryParser {

    private final CsvMapping mapping;

    /** @param mapping null to use {@link CsvTable#suggest} */
    public CsvParser(CsvMapping mapping) {
        this.mapping = mapping;
    }

    @Override
    public Telemetry parse(Path file) throws IOException, ParserException {
        Map<CsvField, Column> columns = (mapping == null ? CsvTable.read(file).suggest() : mapping).columns();
        if (!columns.containsKey(CsvField.TIME)) {
            throw new ParserException("The app does not know which column of the log is the time. "
                    + "Choose the log again and match a column to the time.");
        }
        try (CsvReader reader = new CsvReader(file)) {
            Map<CsvField, Integer> indexes = findColumns(columns, reader);
            CsvConverter converter = new CsvConverter(reader.hasDecimalComma());
            Telemetry telemetry = new Telemetry();
            Long firstTimeUs = null;
            Long lastTimeUs = null;
            while (reader.next()) {
                Map<CsvField, Object> row = readRow(reader, converter, columns, indexes);
                if (row.containsKey(CsvField.TIME)) {
                    add(telemetry, row);
                    lastTimeUs = (Long) row.get(CsvField.TIME);
                    firstTimeUs = firstTimeUs == null ? lastTimeUs : firstTimeUs;
                }
            }
            if (firstTimeUs != null && lastTimeUs < firstTimeUs) {
                throw new ParserException("The log ends earlier than it starts. Sort its rows by time, "
                        + "the oldest first.");
            }
            if (telemetry.getCapabilities().isEmpty()) {
                throw new ParserException("The log has no values in the matched columns. "
                        + "Choose the log again and match other columns.");
            }
            return telemetry;
        }
    }

    private static Map<CsvField, Integer> findColumns(Map<CsvField, Column> columns, CsvReader reader)
            throws ParserException {
        Map<CsvField, Integer> indexes = new EnumMap<>(CsvField.class);
        for (Map.Entry<CsvField, Column> entry : columns.entrySet()) {
            String name = entry.getValue().name();
            int index = reader.columns().indexOf(name);
            if (index < 0) {
                throw new ParserException("The log has no column \"" + name + "\" for \"" + entry.getKey()
                        + "\". Use the original file, or choose the log again and match its columns.");
            }
            indexes.put(entry.getKey(), index);
        }
        return indexes;
    }

    /** The values of the row that are not empty. Nothing if it has no time, whatever else is in it. */
    private static Map<CsvField, Object> readRow(CsvReader reader, CsvConverter converter,
                                                 Map<CsvField, Column> columns, Map<CsvField, Integer> indexes)
            throws ParserException {
        Map<CsvField, Object> values = new EnumMap<>(CsvField.class);
        if (reader.value(indexes.get(CsvField.TIME)) == null) {
            return values;
        }
        for (Map.Entry<CsvField, Integer> entry : indexes.entrySet()) {
            String text = reader.value(entry.getValue());
            if (text == null) {
                continue;
            }
            Column column = columns.get(entry.getKey());
            try {
                values.put(entry.getKey(), converter.convert(entry.getKey(), column.unit(), text));
            } catch (ParserException e) {
                throw new ParserException("Row " + reader.rowNumber() + ", column \"" + column.name() + "\": \""
                        + text + "\" " + e.getMessage() + ".", e);
            }
        }
        return values;
    }

    private static void add(Telemetry t, Map<CsvField, Object> row) {
        long timeUs = (Long) row.get(CsvField.TIME);
        t.addPosition(timeUs, (Double) row.get(CsvField.LATITUDE), (Double) row.get(CsvField.LONGITUDE));
        row.forEach((field, value) -> {
            switch (field) {
                case TIME, LATITUDE, LONGITUDE -> {
                    // Added above.
                }
                case ROLL -> addFloat(t, TelemetryCapability.ROLL_PITCH, t.roll, timeUs, value);
                case PITCH -> addFloat(t, TelemetryCapability.ROLL_PITCH, t.pitch, timeUs, value);
                case HEADING -> addFloat(t, TelemetryCapability.HEADING, t.heading, timeUs, value);
                case ALTITUDE -> addFloat(t, TelemetryCapability.ALTITUDE, t.altitude, timeUs, value);
                case RELATIVE_ALTITUDE ->
                    addFloat(t, TelemetryCapability.RELATIVE_ALTITUDE, t.relativeAltitude, timeUs, value);
                case GROUND_SPEED -> addFloat(t, TelemetryCapability.GROUND_SPEED, t.groundSpeed, timeUs, value);
                case AIR_SPEED -> addFloat(t, TelemetryCapability.AIR_SPEED, t.airSpeed, timeUs, value);
                case VERTICAL_SPEED ->
                    addFloat(t, TelemetryCapability.VERTICAL_SPEED, t.verticalSpeed, timeUs, value);
                case CLIMB_RATE -> addFloat(t, TelemetryCapability.CLIMB_RATE, t.climbRate, timeUs, value);
                case BATTERY_VOLTAGE ->
                    addFloat(t, TelemetryCapability.BATTERY_VOLTAGE, t.batteryVoltage, timeUs, value);
                case BATTERY_CURRENT ->
                    addFloat(t, TelemetryCapability.BATTERY_CURRENT, t.batteryCurrent, timeUs, value);
                case BATTERY_REMAINING ->
                    addInteger(t, TelemetryCapability.BATTERY_REMAINING, t.batteryRemaining, timeUs, value);
                case SATELLITES -> addInteger(t, TelemetryCapability.SATELLITES, t.satellites, timeUs, value);
                case GPS_FIX -> addInteger(t, TelemetryCapability.GPS, t.gpsFix, timeUs, value);
                case RSSI -> addInteger(t, TelemetryCapability.RSSI, t.rssi, timeUs, value);
                case WIND_SPEED -> addFloat(t, TelemetryCapability.WIND_SPEED, t.windSpeed, timeUs, value);
                case WIND_DIRECTION ->
                    addFloat(t, TelemetryCapability.WIND_DIRECTION, t.windDirection, timeUs, value);
                case ARMED -> t.add(TelemetryCapability.ARMED, t.armed, timeUs, (Boolean) value);
                case FLIGHT_MODE -> t.add(TelemetryCapability.FLIGHT_MODE, t.flightMode, timeUs, (String) value);
                case THROTTLE -> addExtra(t, TelemetryCapability.THROTTLE, t.throttle, timeUs, value);
                case BATTERY_USED -> addExtra(t, TelemetryCapability.BATTERY_USED, t.batteryUsed, timeUs, value);
                case BATTERY_POWER -> addExtra(t, TelemetryCapability.BATTERY_POWER, t.batteryPower, timeUs, value);
            }
        });
    }

    private static void addFloat(Telemetry telemetry, TelemetryCapability capability, TimeSeries<Float, ?> series,
                                 long timeUs, Object value) {
        telemetry.add(capability, series, timeUs, ((Double) value).floatValue());
    }

    private static void addExtra(Telemetry telemetry, TelemetryCapability capability, TimeSeries<Float, ?> series,
                                 long timeUs, Object value) {
        telemetry.addExtra(capability, series, timeUs, ((Double) value).floatValue());
    }

    private static void addInteger(Telemetry telemetry, TelemetryCapability capability,
                                   TimeSeries<Integer, ?> series, long timeUs, Object value) {
        telemetry.add(capability, series, timeUs, (int) Math.round((Double) value));
    }
}
