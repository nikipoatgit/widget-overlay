package com.nikipo.ardupilotoverlay.overlay.style.hud;

import com.nikipo.ardupilotoverlay.overlay.style.Drawing;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;

/** Small solid symbols whose shape follows the value. All are drawn into a square at the origin. */
final class HudIcons {

    private static final int BARS = 5;

    private HudIcons() {
    }

    /** An upright battery with a filling level. */
    static void battery(Graphics2D g, double size, double fraction, Color color) {
        double width = size * 0.5;
        double left = (size - width) / 2;
        double top = size * 0.12;
        double height = size - top;
        double line = size * 0.075;
        Drawing.line(g, new RoundRectangle2D.Double(left + line / 2, top + line / 2, width - line, height - line,
                size * 0.14, size * 0.14), color, line);
        g.fill(new Rectangle2D.Double(size * 0.4, size * 0.02, size * 0.2, size * 0.1));
        double inset = line * 2;
        double room = height - 2 * inset;
        g.fill(new Rectangle2D.Double(left + inset, top + inset + room * (1 - fraction), width - 2 * inset,
                room * fraction));
    }

    /** Bars that rise to the right; those that are not reached are pale. */
    static void bars(Graphics2D g, double size, double fraction, Color color) {
        double pitch = size / (BARS - 0.35);
        for (int i = 0; i < BARS; i++) {
            double height = size * (0.24 + 0.68 * i / (BARS - 1));
            // Half a step is enough for the next bar, but nothing never lights one.
            boolean reached = fraction * BARS >= i + 0.5;
            g.setColor(reached ? color : Drawing.faded(color, 0.35));
            g.fill(new Rectangle2D.Double(i * pitch, size * 0.96 - height, pitch * 0.65, height));
        }
    }

    /** An arrowhead that points in a compass direction; pale and pointing up without a direction. */
    static void arrow(Graphics2D g, double size, double degrees, Color color) {
        boolean known = Double.isFinite(degrees);
        Path2D shape = new Path2D.Double();
        shape.moveTo(0, -size * 0.46);
        shape.lineTo(size * 0.34, size * 0.4);
        shape.lineTo(0, size * 0.22);
        shape.lineTo(-size * 0.34, size * 0.4);
        shape.closePath();
        g.translate(size / 2, size / 2);
        g.rotate(Math.toRadians(known ? degrees : 0));
        g.setColor(Drawing.faded(color, known ? 1 : 0.35));
        g.fill(shape);
    }

    /** Two arrowheads; the one in the direction of the climb is bright. */
    static void climb(Graphics2D g, double size, double value, Color color) {
        Color pale = Drawing.faded(color, 0.35);
        double half = size / 2;
        Drawing.pointer(g, half, size * 0.03, size * 0.4, 0, value > 0 ? color : pale);
        Drawing.pointer(g, half, size * 0.97, size * 0.4, 180, value < 0 ? color : pale);
    }
}
