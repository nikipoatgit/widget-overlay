package com.nikipo.ardupilotoverlay.overlay.style.cockpit;

import com.nikipo.ardupilotoverlay.overlay.style.AttitudeReading;
import com.nikipo.ardupilotoverlay.overlay.style.AttitudeStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

/** Sky and ground of the artificial horizons, in muted blue and brown. */
final class CockpitSky {

    static final ColorProperty SKY = new ColorProperty("sky", "Sky", "#4585b5ff", Section.COLORS);
    static final ColorProperty GROUND = new ColorProperty("ground", "Ground", "#85634aff", Section.COLORS);
    static final ColorProperty LINES = new ColorProperty("lineColor", "Lines", "#ffffffff", Section.COLORS);
    static final ColorProperty AIRCRAFT =
            new ColorProperty("aircraftColor", "Aircraft colour", "#f7c14bff", Section.COLORS);

    private static final Color NO_VALUE = new Color(0x26, 0x30, 0x3b, 220);
    private static final double FAR = 20_000;

    private CockpitSky() {
    }

    /**
     * Fills a shape around the origin. Sky and ground are cut out as shapes, because clipping leaves jagged edges.
     *
     * @param depth distance from the horizon at which the colours are darkest
     */
    static void paint(Graphics2D g, StyleInput input, Shape face, AffineTransform horizon, double depth) {
        if (AttitudeReading.attitude(input) == null) {
            g.setColor(NO_VALUE);
            g.fill(face);
            return;
        }
        Area ground = new Area(horizon.createTransformedShape(new Rectangle2D.Double(-FAR, 0, 2 * FAR, FAR)));
        Area sky = new Area(face);
        sky.subtract(ground);
        ground.intersect(new Area(face));
        fill(g, sky, horizon, -depth, input.color(SKY));
        fill(g, ground, horizon, depth, input.color(GROUND));
        Graphics2D inside = (Graphics2D) g.create();
        inside.clip(face);
        Drawing.line(inside, horizon.createTransformedShape(new Line2D.Double(-FAR, 0, FAR, 0)), input.color(LINES),
                input.get(AttitudeStyle.LINE_WIDTH));
        inside.dispose();
    }

    /** Gets a little darker away from the horizon, which gives depth. */
    private static void fill(Graphics2D g, Area area, AffineTransform horizon, double depth, Color color) {
        Point2D near = horizon.transform(new Point2D.Double(0, 0), null);
        Point2D away = horizon.transform(new Point2D.Double(0, depth), null);
        Color darker = new Color((int) (color.getRed() * 0.55), (int) (color.getGreen() * 0.6),
                (int) (color.getBlue() * 0.65), color.getAlpha());
        g.setPaint(new GradientPaint(near, color, away, darker));
        g.fill(area);
    }
}
