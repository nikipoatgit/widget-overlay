package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.style.Drawing;
import com.nikipo.widgetoverlay.overlay.style.Limits;
import com.nikipo.widgetoverlay.overlay.style.NumberReading;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;

/**
 * A tapered needle that turns with the value, for all kinds of dials. The hub on its axis may be left out when only
 * the outer end of the needle shows. Without a value only a pale hub is left.
 */
final class NeedlePart implements Part {

    /** Width of the tip compared to the other end, unless the field "taper" says so. */
    private static final double TAPER = 0.32;

    private final NumberReading reading;
    private final Limits limits;
    private final double taper;
    private final ToDoubleFunction<StyleInput> start;
    private final ToDoubleFunction<StyleInput> sweep;
    private final ToDoubleFunction<StyleInput> from;
    private final ToDoubleFunction<StyleInput> to;
    private final ToDoubleFunction<StyleInput> width;
    private final ToDoubleFunction<StyleInput> hub;
    private final Function<StyleInput, Color> color;

    NeedlePart(Fields fields) {
        reading = fields.numberReading();
        limits = fields.limits();
        taper = fields.has("taper") ? fields.opacity("taper") : TAPER;
        start = fields.number("start");
        sweep = fields.number("sweep");
        // Distances from the axis. A negative one gives the needle a tail.
        from = fields.number("from");
        to = fields.number("to");
        width = fields.number("width");
        hub = fields.has("hub") ? fields.number("hub") : null;
        color = fields.color("color");
    }

    @Override
    public void paint(Graphics2D g, StyleInput input) {
        double value = reading.value(input);
        Color ink = color.apply(input);
        double angle = start.applyAsDouble(input) + sweep.applyAsDouble(input) * limits.fraction(input, value);
        if (Double.isFinite(value) && taper == 1) {
            // Only a line.
            Drawing.tick(g, angle, from.applyAsDouble(input), to.applyAsDouble(input), width.applyAsDouble(input), ink);
        } else if (Double.isFinite(value)) {
            double half = width.applyAsDouble(input) / 2;
            double near = -from.applyAsDouble(input);
            double far = -to.applyAsDouble(input);
            Path2D shape = new Path2D.Double();
            shape.moveTo(-half, near);
            shape.lineTo(-half * taper, far);
            shape.lineTo(half * taper, far);
            shape.lineTo(half, near);
            shape.closePath();
            g.setColor(ink);
            g.fill(AffineTransform.getRotateInstance(Math.toRadians(angle)).createTransformedShape(shape));
        }
        if (hub == null) {
            return;
        }
        double radius = hub.applyAsDouble(input);
        g.setColor(Double.isFinite(value) ? ink : Drawing.faded(ink, 0.4));
        g.fill(new Ellipse2D.Double(-radius, -radius, 2 * radius, 2 * radius));
    }
}
