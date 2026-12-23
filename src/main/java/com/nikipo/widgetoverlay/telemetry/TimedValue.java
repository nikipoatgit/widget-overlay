package com.nikipo.widgetoverlay.telemetry;

public record TimedValue<T>(
                            long timeUs,
                            T value) {}
