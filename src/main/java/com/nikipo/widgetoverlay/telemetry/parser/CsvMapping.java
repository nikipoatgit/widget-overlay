package com.nikipo.widgetoverlay.telemetry.parser;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.EnumMap;
import java.util.Map;

/** Which column of a CSV file holds which value. Saved with the project. */
public final class CsvMapping {

    /** @param unit null if the field has no unit */
    public record Column(String name, CsvUnit unit) {
    }

    private final Map<CsvField, Column> columns = new EnumMap<>(CsvField.class);

    public CsvMapping() {
    }

    @JsonCreator
    CsvMapping(Map<CsvField, Column> columns) {
        this.columns.putAll(columns);
    }

    @JsonValue
    Map<CsvField, Column> columns() {
        return columns;
    }

    /** The column of a value, or null if the file does not have it. */
    public Column get(CsvField field) {
        return columns.get(field);
    }

    /** @param column null if the file does not have the value */
    public void set(CsvField field, Column column) {
        if (column == null) {
            columns.remove(field);
        } else {
            columns.put(field, column);
        }
    }
}
