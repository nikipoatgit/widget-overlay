package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.style.Drawing;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Line2D;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

/**
 * Moves another part with the value, such as a dot in a target or a pointer beside a scale. Nothing is drawn
 * without a value.
 *
 * <p>"across" and "down" say how: {"by": "ROLL", "distance": 80, "per": 40} moves it by 80 for every 40 degrees,
 * and a negative distance the other way. It never goes further than "within" from the place of the part. "trail"
 * is a line from there to the moved part.
 */
final class MovedPart implements Part {

    private record Way(ToDoubleFunction<StyleInput> angle, ToDoubleFunction<StyleInput> distance,
                       ToDoubleFunction<StyleInput> per) {

        static ToDoubleFunction<StyleInput> read(Fields fields, String name) {
            if (!fields.has(name)) {
                return input -> 0;
            }
            Way way = fields.object(name, one -> new Way(Angle.read(one, "by"), one.number("distance"),
                    one.numberFrom(0.001, "per")));
            return input -> way.angle.applyAsDouble(input) / way.per.applyAsDouble(input)
                    * way.distance.applyAsDouble(input);
        }
    }

    private record Trail(Predicate<StyleInput> when, ToDoubleFunction<StyleInput> width,
                         Function<StyleInput, Color> color) {

        static Trail read(Fields fields) {
            return new Trail(fields.condition("when"), fields.numberFrom(0, "width"), fields.color("color"));
        }
    }

    private final ToDoubleFunction<StyleInput> across;
    private final ToDoubleFunction<StyleInput> down;
    private final ToDoubleFunction<StyleInput> within;
    private final Trail trail;
    private final Part content;

    MovedPart(Fields fields) {
        across = Way.read(fields, "across");
        down = Way.read(fields, "down");
        within = fields.has("within") ? fields.numberFrom(0, "within") : input -> Double.POSITIVE_INFINITY;
        trail = fields.has("trail") ? fields.object("trail", Trail::read) : null;
        content = fields.object("content", Parts::read);
    }

    @Override
    public void paint(Graphics2D g, StyleInput input) {
        double x = across.applyAsDouble(input);
        double y = down.applyAsDouble(input);
        if (!Double.isFinite(x) || !Double.isFinite(y)) {
            return;
        }
        double shrink = Math.min(1, within.applyAsDouble(input) / Math.max(1, Math.hypot(x, y)));
        if (trail != null && trail.when.test(input)) {
            Drawing.line(g, new Line2D.Double(0, 0, x * shrink, y * shrink), trail.color.apply(input),
                    trail.width.applyAsDouble(input));
        }
        g.translate(x * shrink, y * shrink);
        content.paint(g, input);
    }
}
