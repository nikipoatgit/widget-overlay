package com.nikipo.widgetoverlay.telemetry;

import java.util.List;

/**
 * The path of a flight as points on a flat map, in metres east (x) and north (y)
 * of where it started. Points that would not be visible on a map are left out.
 */
public final class Route {

    /** A waypoint on the same map. */
    public record Point(int number, double x, double y) {}

    private static final int MAX_POINTS = 1500;
    private static final double METERS_PER_DEGREE = Math.toRadians(1) * 6_371_000;

    private final double startLatitude;
    private final double startLongitude;
    private int size;
    private long[] timesUs;
    private double[] x;
    private double[] y;
    private double[] speeds;
    private double minX;
    private double minY;
    private double maxX;
    private double maxY;
    private final List<Point> waypoints;

    /** The telemetry must have a position. */
    Route(Telemetry telemetry) {
        List<TimedValue<Double>> latitudes = telemetry.latitude.getBuffer();
        size = latitudes.size();
        startLatitude = latitudes.getFirst().value();
        startLongitude = telemetry.longitude.sample(latitudes.getFirst().timeUs());
        timesUs = new long[size];
        x = new double[size];
        y = new double[size];
        for (int i = 0; i < size; i++) {
            timesUs[i] = latitudes.get(i).timeUs();
            x[i] = east(telemetry.longitude.sample(timesUs[i]));
            y[i] = north(latitudes.get(i).value());
            minX = Math.min(minX, x[i]);
            maxX = Math.max(maxX, x[i]);
            minY = Math.min(minY, y[i]);
            maxY = Math.max(maxY, y[i]);
        }
        simplify();
        speeds = new double[size];
        for (int i = 0; i < size; i++) {
            speeds[i] = telemetry.groundSpeed.isEmpty() ? speedAt(i) : telemetry.groundSpeed.sample(timesUs[i]);
        }
        waypoints = telemetry.getWaypoints().stream()
                .map(point -> new Point(point.number(), east(point.longitude()), north(point.latitude()))).toList();
    }

    public double east(double longitude) {
        // The short way round, because longitude jumps from 180 to -180.
        double difference = Math.IEEEremainder(longitude - startLongitude, 360);
        return difference * METERS_PER_DEGREE * Math.cos(Math.toRadians(startLatitude));
    }

    public double north(double latitude) {
        return (latitude - startLatitude) * METERS_PER_DEGREE;
    }

    public int size() { return size; }
    public double x(int index) { return x[index]; }
    public double y(int index) { return y[index]; }
    /** Speed over ground in m/s. */
    public double speed(int index) { return speeds[index]; }
    public double minX() { return minX; }
    public double minY() { return minY; }
    public double maxX() { return maxX; }
    public double maxY() { return maxY; }

    /** The mission in its order, empty if there is none. It can lie outside the limits of the path. */
    public List<Point> waypoints() {
        return waypoints;
    }

    /** Number of points that were reached at a time. */
    public int pointsUntil(long timeUs) {
        int low = 0;
        int high = size;
        while (low < high) {
            int middle = (low + high) >>> 1;
            if (timesUs[middle] <= timeUs) {
                low = middle + 1;
            } else {
                high = middle;
            }
        }
        return low;
    }

    /** Keeps points with a minimum distance, which grows until few enough remain. */
    private void simplify() {
        double distance = Math.max(maxX - minX, maxY - minY) / 400;
        do {
            int kept = 1;
            for (int i = 1; i < size; i++) {
                if (Math.hypot(x[i] - x[kept - 1], y[i] - y[kept - 1]) >= distance && distance > 0) {
                    x[kept] = x[i];
                    y[kept] = y[i];
                    timesUs[kept] = timesUs[i];
                    kept++;
                }
            }
            size = kept;
            distance *= 1.5;
        } while (size > MAX_POINTS);
    }

    private double speedAt(int index) {
        int from = Math.max(0, index - 1);
        int to = Math.min(size - 1, index + 1);
        double seconds = (timesUs[to] - timesUs[from]) / 1_000_000.0;
        return seconds > 0 ? Math.hypot(x[to] - x[from], y[to] - y[from]) / seconds : 0;
    }
}
