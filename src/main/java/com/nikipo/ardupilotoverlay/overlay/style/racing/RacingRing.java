package com.nikipo.ardupilotoverlay.overlay.style.racing;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;

/** Rings made of slanted segments. Angles are like on a compass: 0 is up and 90 is right. */
final class RacingRing {

    /** How far the inner end of a segment lags behind the outer one, in degrees. */
    private static final double LAG = 3;

    private RacingRing() {
    }

    /** Fills a segment around the origin. */
    static void segment(Graphics2D g, double from, double to, double inner, double outer, Color color) {
        Path2D shape = new Path2D.Double();
        shape.moveTo(x(from, outer), y(from, outer));
        shape.lineTo(x(to, outer), y(to, outer));
        shape.lineTo(x(to - LAG, inner), y(to - LAG, inner));
        shape.lineTo(x(from - LAG, inner), y(from - LAG, inner));
        shape.closePath();
        g.setColor(color);
        g.fill(shape);
    }

    static double x(double angle, double radius) {
        return Math.sin(Math.toRadians(angle)) * radius;
    }

    static double y(double angle, double radius) {
        return -Math.cos(Math.toRadians(angle)) * radius;
    }
}
