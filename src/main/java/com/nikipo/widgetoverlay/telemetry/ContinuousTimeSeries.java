package com.nikipo.widgetoverlay.telemetry;

/** Numeric channel that can be interpolated between samples. */
public class ContinuousTimeSeries<T extends Number> extends TimeSeries<T, Double> {

    private final Interpolation interpolation;

    public ContinuousTimeSeries(Interpolation interpolation) {
        this.interpolation = interpolation;
    }

    @Override
    public Double sample(long timeUs) {
        double value = interpolate(timeUs);
        return switch (interpolation) {
            case ANGLE -> value % 360 < 0 ? value % 360 + 360 : value % 360;
            case SIGNED_ANGLE -> Math.IEEEremainder(value, 360);
            case NONE, LINEAR -> value;
        };
    }

    private double interpolate(long timeUs) {
        int index = indexAt(timeUs);
        TimedValue<T> before = get(index);
        double start = before.value().doubleValue();
        // Outside the recorded range the nearest value holds.
        if (timeUs <= before.timeUs() || index == size() - 1 || interpolation == Interpolation.NONE) {
            return start;
        }

        TimedValue<T> after = get(index + 1);
        double difference = after.value().doubleValue() - start;
        if (interpolation != Interpolation.LINEAR) {
            // Interpolate across the shortest arc; otherwise a heading near north
            // can incorrectly rotate almost a full circle through east or west.
            difference = Math.IEEEremainder(difference, 360);
        }
        double ratio = (double) (timeUs - before.timeUs()) / (after.timeUs() - before.timeUs());
        return start + ratio * difference;
    }
}
