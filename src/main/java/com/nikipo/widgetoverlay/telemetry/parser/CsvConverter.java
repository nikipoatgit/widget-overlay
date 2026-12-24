package com.nikipo.widgetoverlay.telemetry.parser;

import java.time.DateTimeException;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.temporal.ChronoField;
import java.time.temporal.TemporalAccessor;
import java.util.Locale;

/** Turns the text of a cell into a value of the app. Remembers the last time of day, so use one for each file. */
final class CsvConverter {

    private static final DateTimeFormatter DATE_TIME = new DateTimeFormatterBuilder()
            .parseCaseInsensitive()
            .appendPattern("[uuuu-M-d['T'][' ']][d.M.uuuu' ']H:mm:ss")
            .appendFraction(ChronoField.NANO_OF_SECOND, 0, 9, true)
            .appendPattern("[' '][XXX][XX][X]")
            .toFormatter(Locale.ROOT);
    private static final long SECOND_US = 1_000_000;
    private static final long DAY_US = 24 * 3600 * SECOND_US;

    private final boolean decimalComma;
    private long day;
    private long lastTimeOfDayUs;

    CsvConverter(boolean decimalComma) {
        this.decimalComma = decimalComma;
    }

    /**
     * Microseconds as Long for the time, otherwise a Double, or a Boolean or String for armed and flight mode.
     *
     * @throws ParserException whose message continues a sentence that starts with the text
     */
    Object convert(CsvField field, CsvUnit unit, String text) throws ParserException {
        return switch (field) {
            case TIME -> unit == CsvUnit.DATE_TIME ? parseDateTime(text) : Math.round(parseNumber(unit, text));
            case ARMED -> parseBoolean(text);
            case FLIGHT_MODE -> text;
            default -> parseNumber(unit, text);
        };
    }

    private double parseNumber(CsvUnit unit, String text) throws ParserException {
        try {
            double number = Double.parseDouble(decimalComma ? text.replace(',', '.') : text);
            return unit == null ? number : unit.convert(number);
        } catch (NumberFormatException e) {
            throw new ParserException("is not a number", e);
        }
    }

    private long parseDateTime(String text) throws ParserException {
        try {
            TemporalAccessor moment = DATE_TIME.parse(text.replace('/', '-').replace(',', '.'));
            long timeOfDayUs = LocalTime.from(moment).toNanoOfDay() / 1000;
            if (!moment.isSupported(ChronoField.EPOCH_DAY)) {
                return continueAfterMidnight(timeOfDayUs);
            }
            long offsetSeconds = moment.isSupported(ChronoField.OFFSET_SECONDS)
                    ? moment.getLong(ChronoField.OFFSET_SECONDS) : 0;
            return moment.getLong(ChronoField.EPOCH_DAY) * DAY_US + timeOfDayUs - offsetSeconds * SECOND_US;
        } catch (DateTimeException e) {
            throw new ParserException("is not a date and time such as 2026-05-31 14:05:09, or a time such as 14:05:09",
                    e);
        }
    }

    /** A small step back is only an inexact clock. */
    private long continueAfterMidnight(long timeOfDayUs) {
        if (timeOfDayUs < lastTimeOfDayUs - DAY_US / 2) {
            day++;
        }
        lastTimeOfDayUs = timeOfDayUs;
        return day * DAY_US + timeOfDayUs;
    }

    private static boolean parseBoolean(String text) throws ParserException {
        return switch (text.toLowerCase(Locale.ROOT)) {
            case "1", "true", "yes", "armed", "on" -> true;
            case "0", "false", "no", "disarmed", "off" -> false;
            default -> throw new ParserException("is not yes or no");
        };
    }
}
