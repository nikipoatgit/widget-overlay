package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.style.AttitudeReading;
import com.nikipo.widgetoverlay.overlay.style.AttitudeDrawing;
import com.nikipo.widgetoverlay.overlay.style.Drawing;
import com.nikipo.widgetoverlay.overlay.widget.Attitude;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

/** Sky, ground and the horizon between them, in a round or rectangular window around the place of the part. */
final class HorizonPart implements Part {

    /** Beyond the window at any usual angle. */
    private static final double FAR = 20_000;
    private static final Function<StyleInput, Color> NOTHING = input -> null;

    private final ToDoubleFunction<StyleInput> width;
    private final ToDoubleFunction<StyleInput> height;
    private final Predicate<StyleInput> round;
    private final ToDoubleFunction<StyleInput> corners;
    private final ToDoubleFunction<StyleInput> range;
    private final Function<StyleInput, Color> sky;
    private final Function<StyleInput, Color> ground;
    private final boolean skyBehindGround;
    private final Function<StyleInput, Color> empty;
    private final double darkerAt;
    private final Function<StyleInput, Color> line;
    private final ToDoubleFunction<StyleInput> lineWidth;
    private final ToDoubleFunction<StyleInput> far;
    private final boolean cut;
    private final boolean wholePixels;
    private final double lineInset;
    private final Part inside;

    HorizonPart(Fields fields) {
        width = fields.numberFrom(1, "width");
        height = fields.numberFrom(1, "height");
        round = fields.has("round") ? fields.condition("round") : input -> false;
        corners = fields.numberOr("corners", 0);
        // Degrees of pitch from the top to the bottom.
        range = fields.numberFrom(1, "range");
        sky = colorOrNothing(fields, "sky");
        ground = colorOrNothing(fields, "ground");
        // Matters for a see-through ground only.
        skyBehindGround = fields.has("skyBehindGround") && fields.flag("skyBehindGround");
        // Fills the window while there is no value.
        empty = colorOrNothing(fields, "empty");
        // Sky and ground get darker up to this distance from the horizon, compared to the height.
        darkerAt = fields.has("darkerAt") ? fields.constant("darkerAt") : 0;
        // May be left out, for example when two parts draw sky and ground.
        line = colorOrNothing(fields, "line");
        lineWidth = fields.numberOr("lineWidth", 0);
        // How far sky, ground and line reach from the middle. An even further horizon is not drawn any more.
        far = fields.numberOr("far", FAR);
        // Whether the window has hard edges, so that nothing shines through beside a block of another colour.
        wholePixels = fields.has("wholePixels") && fields.flag("wholePixels");
        // Whether the window cuts the line off. If not, the window is a circle as high as "height" and the round
        // ends of the line lie on it.
        cut = !fields.has("cut") || fields.flag("cut");
        // How much shorter such a line is at each end.
        lineInset = fields.has("lineInset") ? fields.constant("lineInset") : 0;
        // A part around the middle that the window cuts off, such as pitch lines.
        inside = fields.has("inside") ? fields.object("inside", Parts::read) : null;
    }

    private static Function<StyleInput, Color> colorOrNothing(Fields fields, String name) {
        return fields.has(name) ? fields.color(name) : NOTHING;
    }

    @Override
    public void paint(Graphics2D g, StyleInput input) {
        PanelEdge.paintInContent(g, (own, x, y) -> {
            own.translate(x, y);
            paintHere(own, input);
        });
    }

    private void paintHere(Graphics2D g, StyleInput input) {
        Shape window = window(input);
        Attitude attitude = AttitudeReading.attitude(input);
        if (attitude == null) {
            fill(g, window, empty.apply(input), null, 0);
            return;
        }
        double unitsPerDegree = height.applyAsDouble(input) / range.applyAsDouble(input);
        if (cut) {
            paintWindow(g, input, window, AttitudeDrawing.horizon(attitude, unitsPerDegree));
        } else {
            paintDisc(g, input, attitude.roll(), attitude.pitch() * unitsPerDegree);
        }
        if (inside != null) {
            Graphics2D clipped = (Graphics2D) g.create();
            clipped.clip(window);
            inside.paint(clipped, input);
            clipped.dispose();
        }
    }

    private void paintWindow(Graphics2D g, StyleInput input, Shape window, AffineTransform horizon) {
        double end = far.applyAsDouble(input);
        // Cut out as shapes, because clipping leaves jagged edges.
        Area below = new Area(horizon.createTransformedShape(new Rectangle2D.Double(-end, 0, 2 * end, end)));
        Shape above = window;
        if (!skyBehindGround) {
            Area rest = new Area(window);
            rest.subtract(below);
            above = rest;
        }
        if (!wholePixels) {
            below.intersect(new Area(window));
        }
        double depth = darkerAt * height.applyAsDouble(input);
        Graphics2D clipped = (Graphics2D) g.create();
        clipped.clip(window);
        Graphics2D area = wholePixels ? clipped : g;
        fill(area, above, sky.apply(input), horizon, -depth);
        fill(area, below, ground.apply(input), horizon, depth);
        paintLine(clipped, input, horizon, end);
        clipped.dispose();
    }

    /** Sky and ground are parts of a circle along the horizon, which gives smooth edges without clipping. */
    private void paintDisc(Graphics2D g, StyleInput input, double roll, double distance) {
        double radius = height.applyAsDouble(input) / 2;
        double y = Math.max(-radius, Math.min(radius, distance));
        double angle = Math.toDegrees(Math.asin(y / radius));
        double depth = darkerAt * 2 * radius;
        AffineTransform horizon = AffineTransform.getTranslateInstance(0, distance);
        Graphics2D turned = (Graphics2D) g.create();
        turned.rotate(Math.toRadians(-roll));
        fill(turned, skyBehindGround ? segment(radius, 0, 360) : segment(radius, -angle, 180 + 2 * angle),
                sky.apply(input), horizon, -depth);
        fill(turned, segment(radius, 180 + angle, 180 - 2 * angle), ground.apply(input), horizon, depth);
        if (Math.abs(distance) < radius) {
            paintLine(turned, input, horizon, Math.sqrt(radius * radius - y * y) - lineInset);
        }
        turned.dispose();
    }

    /** Part of a circle between two points on it, with angles as Java2D counts them. */
    private static Shape segment(double radius, double start, double extent) {
        return new Arc2D.Double(-radius, -radius, 2 * radius, 2 * radius, start, extent, Arc2D.CHORD);
    }

    private Shape window(StyleInput input) {
        double w = width.applyAsDouble(input);
        double h = height.applyAsDouble(input);
        double corner = 2 * corners.applyAsDouble(input);
        return round.test(input) ? new Ellipse2D.Double(-w / 2, -h / 2, w, h)
                : corner == 0 ? new Rectangle2D.Double(-w / 2, -h / 2, w, h)
                        : new RoundRectangle2D.Double(-w / 2, -h / 2, w, h, corner, corner);
    }

    private void paintLine(Graphics2D g, StyleInput input, AffineTransform horizon, double end) {
        Color color = line.apply(input);
        if (color != null) {
            Drawing.line(g, horizon.createTransformedShape(new Line2D.Double(-end, 0, end, 0)), color,
                    lineWidth.applyAsDouble(input));
        }
    }

    /** @param depth where the colour is darkest, below the horizon or, if negative, above it; 0 for a plain colour */
    private static void fill(Graphics2D g, Shape area, Color color, AffineTransform horizon, double depth) {
        if (color == null) {
            return;
        }
        g.setColor(color);
        if (depth != 0) {
            Point2D near = horizon.transform(new Point2D.Double(0, 0), null);
            Point2D away = horizon.transform(new Point2D.Double(0, depth), null);
            g.setPaint(new GradientPaint(near, color, away, new Color((int) (color.getRed() * 0.55),
                    (int) (color.getGreen() * 0.6), (int) (color.getBlue() * 0.65), color.getAlpha())));
        }
        g.fill(area);
    }
}
