package com.nikipo.ardupilotoverlay.telemetry.parser;

import com.nikipo.ardupilotoverlay.telemetry.Telemetry;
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

    public static Telemetry load(Path file) throws IOException, ParserException {
        String name = file.getFileName().toString();
        String extension = name.substring(name.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        TelemetryParser parser = switch (extension) {
            case "bin" -> new BinParser();
            case "csv" -> new CsvParser();
            case "tlog" -> new TLogParser();
            default -> throw new ParserException("Unsupported telemetry file: " + name);
        };
        Telemetry telemetry = parser.parse(file);
        logger.info("Read {}: {} s, {}", file, Math.round(telemetry.getDurationSeconds()),
                telemetry.getCapabilities());
        return telemetry;
    }
}
