package com.nikipo.widgetoverlay.telemetry.parser;

import com.nikipo.widgetoverlay.telemetry.Telemetry;

import java.io.IOException;
import java.nio.file.Path;

public interface TelemetryParser {

    Telemetry parse(Path file)
            throws IOException, ParserException;

}