package com.nikipo.widgetoverlay.telemetry.parser;

import com.nikipo.widgetoverlay.telemetry.ContinuousTimeSeries;
import com.nikipo.widgetoverlay.telemetry.Telemetry;
import com.nikipo.widgetoverlay.telemetry.TelemetryCapability;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class CsvParser implements TelemetryParser {
    @Override
    public Telemetry parse(Path file) throws IOException, ParserException {
        if (file == null) {
            throw new ParserException("CSV file must not be null");
        }

        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .setAllowMissingColumnNames(true)
                .setIgnoreEmptyLines(true)
                .setTrim(true)
                .get();

        try (CSVParser parser = CSVParser.parse(file, StandardCharsets.UTF_8, format)) {
            Map<String, String> headers = new HashMap<>();
            for (String header : parser.getHeaderNames()) {
                // Normalization lets exports vary in punctuation and casing
                // without duplicating every accepted spelling.
                headers.put(normalize(header), header);
            }

            String timeHeader = findHeader(headers, "timeus", "timestampus", "time", "timestamp");
            if (timeHeader == null) {
                throw new ParserException("CSV must contain a time or timestamp column");
            }

            Telemetry telemetry = new Telemetry();
            int rowNumber = 1;
            for (CSVRecord record : parser) {
                rowNumber++;
                if (!hasValue(record, timeHeader)) {
                    continue;
                }

                try {
                    long timeUs = parseTime(record.get(timeHeader), normalize(timeHeader));
                    addContinuous(record, headers, timeUs, telemetry);
                    addDiscrete(record, headers, timeUs, telemetry);
                } catch (RuntimeException e) {
                    throw new ParserException("Invalid CSV data at row " + rowNumber, e);
                }
            }

            if (telemetry.getCapabilities().isEmpty()) {
                throw new ParserException("CSV contains no telemetry samples");
            }
            return telemetry;
        }
    }

    private static void addContinuous(CSVRecord record, Map<String, String> headers,
                                      long timeUs, Telemetry telemetry) {
        addFloat(record, headers, timeUs, telemetry, telemetry.roll, TelemetryCapability.ROLL_PITCH, "roll");
        addFloat(record, headers, timeUs, telemetry, telemetry.pitch, TelemetryCapability.ROLL_PITCH, "pitch");
        addFloat(record, headers, timeUs, telemetry, telemetry.heading, TelemetryCapability.HEADING, "heading", "yaw");
        telemetry.addPosition(timeUs, readDouble(record, headers, "latitude", "lat"),
                readDouble(record, headers, "longitude", "lng", "lon"));
        addFloat(record, headers, timeUs, telemetry, telemetry.altitude, TelemetryCapability.ALTITUDE, "altitude",
                "alt");
        addFloat(record, headers, timeUs, telemetry, telemetry.relativeAltitude, TelemetryCapability.RELATIVE_ALTITUDE,
                "relativealtitude", "relalt");
        addFloat(record, headers, timeUs, telemetry, telemetry.groundSpeed, TelemetryCapability.GROUND_SPEED,
                "groundspeed", "speed");
        addFloat(record, headers, timeUs, telemetry, telemetry.airSpeed, TelemetryCapability.AIR_SPEED, "airspeed");
        addFloat(record, headers, timeUs, telemetry, telemetry.verticalSpeed, TelemetryCapability.VERTICAL_SPEED,
                "verticalspeed");
        addFloat(record, headers, timeUs, telemetry, telemetry.climbRate, TelemetryCapability.CLIMB_RATE, "climbrate");
        addFloat(record, headers, timeUs, telemetry, telemetry.batteryVoltage, TelemetryCapability.BATTERY_VOLTAGE,
                "batteryvoltage", "voltage", "volt");
        addFloat(record, headers, timeUs, telemetry, telemetry.batteryCurrent, TelemetryCapability.BATTERY_CURRENT,
                "batterycurrent", "current", "curr");
        addFloat(record, headers, timeUs, telemetry, telemetry.windSpeed, TelemetryCapability.WIND_SPEED, "windspeed");
        addFloat(record, headers, timeUs, telemetry, telemetry.windDirection, TelemetryCapability.WIND_DIRECTION,
                "winddirection", "winddir");
    }

    private static void addDiscrete(CSVRecord record, Map<String, String> headers,
                                    long timeUs, Telemetry telemetry) {
        addInteger(record, headers, timeUs, telemetry, telemetry.batteryRemaining,
                TelemetryCapability.BATTERY_REMAINING, "batteryremaining", "remaining", "rempct");
        addInteger(record, headers, timeUs, telemetry, telemetry.satellites,
                TelemetryCapability.SATELLITES, "satellites", "numsatellites", "nsats");
        addInteger(record, headers, timeUs, telemetry, telemetry.gpsFix,
                TelemetryCapability.GPS, "gpsfix", "gpsstatus", "fix");
        addInteger(record, headers, timeUs, telemetry, telemetry.rssi,
                TelemetryCapability.RSSI, "rssi", "signalstrength");

        String armedHeader = findHeader(headers, "armed");
        if (armedHeader != null && hasValue(record, armedHeader)) {
            telemetry.add(TelemetryCapability.ARMED, telemetry.armed, timeUs, parseBoolean(record.get(armedHeader)));
        }

        String modeHeader = findHeader(headers, "flightmode", "mode");
        if (modeHeader != null && hasValue(record, modeHeader)) {
            telemetry.add(TelemetryCapability.FLIGHT_MODE, telemetry.flightMode, timeUs, record.get(modeHeader));
        }
    }

    private static void addFloat(CSVRecord record, Map<String, String> headers, long timeUs,
                                 Telemetry telemetry, ContinuousTimeSeries<Float> series,
                                 TelemetryCapability capability, String... names) {
        String header = findHeader(headers, names);
        if (header != null && hasValue(record, header)) {
            telemetry.add(capability, series, timeUs, Float.parseFloat(record.get(header)));
        }
    }

    /** The value of the first matching column, or null. */
    private static Double readDouble(CSVRecord record, Map<String, String> headers, String... names) {
        String header = findHeader(headers, names);
        return header != null && hasValue(record, header) ? Double.valueOf(record.get(header)) : null;
    }

    private static void addInteger(CSVRecord record, Map<String, String> headers, long timeUs,
                                   Telemetry telemetry, ContinuousTimeSeries<Integer> series,
                                   TelemetryCapability capability, String... names) {
        String header = findHeader(headers, names);
        if (header != null && hasValue(record, header)) {
            telemetry.add(capability, series, timeUs, (int) Math.round(Double.parseDouble(record.get(header))));
        }
    }

    private static String findHeader(Map<String, String> headers, String... names) {
        for (String name : names) {
            String header = headers.get(normalize(name));
            if (header != null) {
                return header;
            }
        }
        return null;
    }

    /** Rows can be shorter than the header, and many tools write NaN for a missing value. */
    private static boolean hasValue(CSVRecord record, String header) {
        return record.isSet(header) && !record.get(header).isBlank() && !record.get(header).equalsIgnoreCase("nan");
    }

    private static long parseTime(String value, String normalizedHeader) {
        double numeric = Double.parseDouble(value);
        // Internally all telemetry uses microseconds, while CSV exports often
        // use human-readable seconds or explicitly named microseconds.
        if (normalizedHeader.endsWith("us")) {
            return Math.round(numeric);
        }
        return Math.round(numeric * 1_000_000.0);
    }

    private static boolean parseBoolean(String value) {
        return switch (value.trim().toLowerCase(Locale.ROOT)) {
            case "1", "true", "yes", "armed", "on" -> true;
            case "0", "false", "no", "disarmed", "off" -> false;
            default -> throw new IllegalArgumentException("Unsupported boolean value: " + value);
        };
    }

    private static String normalize(String value) {
        return value.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }

}
