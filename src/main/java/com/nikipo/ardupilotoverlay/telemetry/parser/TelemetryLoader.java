package com.nikipo.ardupilotoverlay.telemetry.parser;

import com.nikipo.ardupilotoverlay.telemetry.Telemetry;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Locale;

/** Picks the parser that matches a telemetry file's extension. */
public final class TelemetryLoader {

    private TelemetryLoader() {
    }

    public static Telemetry load(Path file) throws IOException, ParserException {
        String name = file.getFileName().toString();
        String extension = name.substring(name.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        TelemetryParser parser = switch (extension) {
            case "bin" -> new BinParser();
            case "csv" -> new CsvParser();
            case "tlog" -> new TLogParser();
            default -> throw new ParserException("Unsupported telemetry file: " + name);
        };
        return parser.parse(file);
    }
}
