package com.nikipo.widgetoverlay.telemetry.parser;

import java.util.List;
import java.util.Locale;

/**
 * What a column probably holds, judged by its name.
 *
 * @param unit null if the name does not contain one
 * @param rank how well the name fits, 0 is best
 */
record CsvGuess(CsvField field, CsvUnit unit, int rank) {

    /** Returns null for an unknown name. */
    static CsvGuess of(String header) {
        String name = normalize(header);
        for (CsvField field : CsvField.values()) {
            for (CsvUnit unit : field.units()) {
                for (String spelling : unit.spellings()) {
                    if (name.endsWith(spelling)
                            && field.names().contains(name.substring(0, name.length() - spelling.length()))) {
                        return new CsvGuess(field, unit,
                                rank(field, name, name.substring(0, name.length() - spelling.length())));
                    }
                }
            }
            if (field.names().contains(name)) {
                return new CsvGuess(field, null, rank(field, name, name));
            }
        }
        return null;
    }

    /** The unit at the end of a name, such as "Height (feet)", whatever else the column is called. Null if none. */
    static CsvUnit unitIn(String header, CsvField field) {
        CsvGuess guess = of(header);
        if (guess != null && guess.unit() != null && field.units().contains(guess.unit())) {
            return guess.unit();
        }
        String end = normalize(header.substring(1 + Math.max(header.lastIndexOf('('),
                Math.max(header.lastIndexOf('['), Math.max(header.lastIndexOf('_'), header.lastIndexOf(' '))))));
        return field.units().stream().filter(unit -> unit.spellings().contains(end)).findFirst().orElse(null);
    }

    private static int rank(CsvField field, String wholeName, String nameWithoutUnit) {
        List<String> first = field.firstNames();
        return first.contains(wholeName) ? first.indexOf(wholeName)
                : first.size() + field.names().indexOf(nameWithoutUnit);
    }

    /** Programs differ in capitals and punctuation, so only letters and digits count. */
    private static String normalize(String header) {
        return header.toLowerCase(Locale.ROOT)
                .replaceAll("\\b0(\\.0)?\\s*(-|–|\\.\\.+)\\s*1(\\.0)?(?![\\d.])", "0to1")
                .replaceAll("[µμ]", "u")
                .replace("%", "percent")
                .replaceAll("[^a-z0-9]", "");
    }
}
