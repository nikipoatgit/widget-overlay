package com.nikipo.ardupilotoverlay.overlay.model;

/** Converts displayed values. Telemetry is always recorded in metric units. */
public enum UnitSystem {
    METRIC,
    IMPERIAL;

    private static final double FEET_PER_METER = 3.28084;
    private static final double MPH_PER_METER_PER_SECOND = 2.23694;

    public double convert(double value, String unit) {
        if (this == METRIC) {
            return value;
        }
        return switch (unit.trim()) {
            case "m" -> value * FEET_PER_METER;
            case "m/s" -> value * MPH_PER_METER_PER_SECOND;
            default -> value;
        };
    }

    /** The end or step of a metric scale as a round number that suits the shown unit. */
    public double convertScale(double value, String unit) {
        if (this == METRIC) {
            return value;
        }
        return switch (unit.trim()) {
            case "m" -> value * 5;
            case "m/s" -> value * 2;
            default -> value;
        };
    }

    public String unitFor(String unit) {
        if (this == METRIC) {
            return unit;
        }
        return switch (unit.trim()) {
            case "m" -> " ft";
            case "m/s" -> " mph";
            default -> unit;
        };
    }

    @Override
    public String toString() {
        return this == METRIC ? "Metric" : "Imperial";
    }
}
