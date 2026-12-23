package com.nikipo.ardupilotoverlay.overlay.editor;

import java.util.ArrayList;
import java.util.List;

/** Lines that a moved widget stops at, for one direction. Edges stop at edges, middles at middles. */
final class Snapper {

    /** How close a turned widget must be to a right angle, in degrees. */
    private static final double ANGLE_DISTANCE = 6;

    /**
     * @param start where the widget starts after snapping
     * @param line  the line that it stopped at
     */
    record Snap(double start, double line) {
    }

    private final List<Double> edges = new ArrayList<>();
    private final List<Double> middles = new ArrayList<>();

    void addBox(double start, double size) {
        edges.add(start);
        edges.add(start + size);
        middles.add(start + size / 2);
    }

    void addEdge(double line) {
        edges.add(line);
    }

    /** The nearest place where the widget touches a line, or null if none is within the distance. */
    Snap snap(double start, double size, double distance) {
        Snap best = null;
        for (double line : edges) {
            best = nearer(best, new Snap(line, line), start, distance);
            best = nearer(best, new Snap(line - size, line), start, distance);
        }
        for (double line : middles) {
            best = nearer(best, new Snap(line - size / 2, line), start, distance);
        }
        return best;
    }

    private static Snap nearer(Snap best, Snap candidate, double start, double distance) {
        double limit = best == null ? distance : Math.abs(best.start() - start);
        double shift = Math.abs(candidate.start() - start);
        return shift < limit || best == null && shift == limit ? candidate : best;
    }

    /** The nearest right angle if the angle is close to one, otherwise the same angle. */
    static double snapAngle(double degrees) {
        double rightAngle = Math.round(degrees / 90) * 90;
        return Math.abs(degrees - rightAngle) <= ANGLE_DISTANCE ? rightAngle : degrees;
    }
}
