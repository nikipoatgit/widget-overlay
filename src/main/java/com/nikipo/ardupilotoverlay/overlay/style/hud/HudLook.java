package com.nikipo.ardupilotoverlay.overlay.style.hud;

import com.nikipo.ardupilotoverlay.overlay.style.AttitudeStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.LevelColors;
import com.nikipo.ardupilotoverlay.overlay.style.StateColors;
import com.nikipo.ardupilotoverlay.overlay.widget.Attitude;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;

/** The colours and symbols that make all HUD styles one family. */
final class HudLook {

    static final String GREEN = "#62f5a4ff";
    static final String WHITE = "#ffffffff";
    static final String FONT = "B612";

    /** The one colour of a HUD. The user finds it under the same name in every style. */
    static final ColorProperty COLOR = color(GREEN);
    static final ColorProperty LABEL = Drawing.labelColor("#b4f9d2ff");
    static final ColorProperty TRACK = Drawing.track("#62f5a466");

    static final LevelColors LEVELS = new LevelColors(GREEN, "#ffc857ff", "#ff9a76ff");
    static final StateColors STATES = new StateColors(GREEN, WHITE, GREEN, "#ffc857ff", "#ff9a76ff");

    private HudLook() {
    }

    static ColorProperty color(String color) {
        return new ColorProperty("hudColor", "HUD colour", color, Section.COLORS);
    }

    static NumberProperty lineWidth() {
        return AttitudeStyle.LINE_WIDTH;
    }

    static void line(Graphics2D g, double x1, double y1, double x2, double y2, Color color, double width) {
        Drawing.line(g, new Line2D.Double(x1, y1, x2, y2), color, width);
    }

    /** A line of equal dashes that starts and ends with a full dash. */
    static void dashed(Graphics2D g, double x1, double x2, double y, int dashes, Color color, double width) {
        // Gaps are half as long as dashes.
        double dash = Math.abs(x2 - x1) / (1.5 * dashes - 0.5);
        for (int i = 0; i < dashes; i++) {
            double start = x1 + Math.signum(x2 - x1) * i * 1.5 * dash;
            g.setColor(color);
            g.setStroke(new BasicStroke((float) width, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
            g.draw(new Line2D.Double(start, y, start + Math.signum(x2 - x1) * dash, y));
        }
    }

    static void dot(Graphics2D g, double x, double y, double diameter, Color color) {
        g.setColor(color);
        g.fill(new Ellipse2D.Double(x - diameter / 2, y - diameter / 2, diameter, diameter));
    }

    /**
     * A box that is open at the top and bottom.
     *
     * @param arm   how far the lines go around each corner
     * @param notch side with a tip that points outwards: -1 left, 1 right, 0 none
     */
    static void bracket(Graphics2D g, double x, double y, double width, double height, double arm, int notch,
                        Color color, double lineWidth) {
        for (int side : new int[]{-1, 1}) {
            double edge = side < 0 ? x : x + width;
            Path2D line = new Path2D.Double();
            line.moveTo(edge - side * arm, y);
            line.lineTo(edge, y);
            if (side == notch) {
                line.lineTo(edge, y + height / 2 - 9);
                line.lineTo(edge + side * 10, y + height / 2);
                line.lineTo(edge, y + height / 2 + 9);
            }
            line.lineTo(edge, y + height);
            line.lineTo(edge - side * arm, y + height);
            Drawing.line(g, line, color, lineWidth);
        }
    }

    /** Only the four corners of a box. */
    static void corners(Graphics2D g, double x, double y, double width, double height, double arm,
                        Color color, double lineWidth) {
        for (int right = 0; right <= 1; right++) {
            for (int bottom = 0; bottom <= 1; bottom++) {
                double cornerX = x + right * width;
                double cornerY = y + bottom * height;
                Path2D line = new Path2D.Double();
                line.moveTo(cornerX + (right == 0 ? arm : -arm), cornerY);
                line.lineTo(cornerX, cornerY);
                line.lineTo(cornerX, cornerY + (bottom == 0 ? arm : -arm));
                Drawing.line(g, line, color, lineWidth);
            }
        }
    }

    /** Where the horizon leaves an ellipse with the half axes a and b, so that it is never cut off by an edge. */
    static double[] horizonEnds(Attitude attitude, double unitsPerDegree, double a, double b) {
        double roll = Math.toRadians(-attitude.roll());
        double offset = attitude.pitch() * unitsPerDegree;
        double dx = Math.cos(roll) / a;
        double dy = Math.sin(roll) / b;
        double x = -Math.sin(roll) * offset / a;
        double y = Math.cos(roll) * offset / b;
        double square = dx * dx + dy * dy;
        double middle = -(x * dx + y * dy) / square;
        double inside = middle * middle - (x * x + y * y - 1) / square;
        double half = inside > 0 ? Math.sqrt(inside) : 0;
        return inside > 0 ? new double[]{middle - half, middle + half} : new double[]{0, 0};
    }

    /** The colour of a mark that gets paler towards the end of a moving scale. */
    static Color fading(Color color, double distance, double end) {
        return Drawing.faded(color, Math.max(0, Math.min(1, (end - Math.abs(distance)) / (0.3 * end))));
    }
}
