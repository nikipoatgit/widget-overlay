package com.nikipo.ardupilotoverlay.telemetry;

/** Numeric channel that can be interpolated between samples. */
public class ContinuousTimeSeries<T extends Number> extends TimeSeries<T, Double> {

    private final Interpolation interpolation;

    public ContinuousTimeSeries(Interpolation interpolation) {
        this.interpolation = interpolation;
    }

    @Override
    public Double sample(long timeUs) {
        int index = indexAt(timeUs);
        TimedValue<T> before = get(index);
        double start = before.value().doubleValue();
        // Outside the recorded range the nearest value holds.
        if (timeUs <= before.timeUs() || index == size() - 1 || interpolation == Interpolation.NONE) {
            return start;
        }

        TimedValue<T> after = get(index + 1);
        double difference = after.value().doubleValue() - start;
        double ratio = (double) (timeUs - before.timeUs()) / (after.timeUs() - before.timeUs());
        return interpolation == Interpolation.ANGLE
                ? interpolateAngle(start, difference, ratio)
                : start + ratio * difference;
    }

    private static double interpolateAngle(double start, double difference, double ratio) {
        // Interpolate across the shortest arc; otherwise a heading near north
        // can incorrectly rotate almost a full circle through east or west.
        if (difference > 180) {
            difference -= 360;
        } else if (difference < -180) {
            difference += 360;
        }
        double angle = start + ratio * difference;
        if (angle < 0) {
            return angle + 360;
        }
        return angle >= 360 ? angle - 360 : angle;
    }
}
