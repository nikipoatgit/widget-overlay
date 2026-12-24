package com.nikipo.widgetoverlay.telemetry.parser;

import com.nikipo.widgetoverlay.telemetry.Telemetry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Locale;

/** Picks the parser that matches a telemetry file's extension. */
public final class TelemetryLoader {

    private static final Logger logger = LoggerFactory.getLogger(TelemetryLoader.class);

    private TelemetryLoader() {
    }

    /** @param mapping the columns of a CSV file, or null to guess them. Other formats do not need it */
    public static Telemetry load(Path file, CsvMapping mapping) throws IOException, ParserException {
        String name = file.getFileName().toString();
        String extension = name.substring(name.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        TelemetryParser parser = switch (extension) {
            case "bin" -> new BinParser();
            case "csv" -> new CsvParser(mapping);
            case "tlog" -> new TLogParser();
            default -> throw new ParserException("Unsupported telemetry file: " + name);
        };
        Telemetry telemetry = parser.parse(file);
        logger.info("Read {}: {} s, {}", file, Math.round(telemetry.getDurationSeconds()),
                telemetry.getCapabilities());
        return telemetry;
    }
}
