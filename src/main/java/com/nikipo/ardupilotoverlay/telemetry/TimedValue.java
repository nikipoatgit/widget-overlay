package com.nikipo.ardupilotoverlay.telemetry;

public record TimedValue<T>(
                            long timeUs,
                            T value) {}
