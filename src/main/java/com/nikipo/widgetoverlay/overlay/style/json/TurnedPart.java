package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.widget.StyleInput;
import com.nikipo.widgetoverlay.overlay.widget.WidgetStyle.Size;

import java.awt.Graphics2D;
import java.util.function.ToDoubleFunction;

/**
 * Turns another part around the place of this one, such as an arrow with the wind. Without a value it stays upright.
 * With "distance", the part is moved that far in the direction of the angle and not turned itself, like a letter on a
 * dial.
 * With "radius" the content is drawn for a radius of 1, and grows to this part of the room around it, so that an
 * arrow fits a block of any size.
 */
final class TurnedPart implements Part {

    private final ToDoubleFunction<StyleInput> angle;
    private final ToDoubleFunction<StyleInput> times;
    private final ToDoubleFunction<StyleInput> plus;
    private final ToDoubleFunction<StyleInput> radius;
    private final ToDoubleFunction<StyleInput> distance;
    private final Part content;

    TurnedPart(Fields fields) {
        angle = Angle.read(fields, "by");
        // -1 turns against the angle, as a compass card does.
        times = fields.numberOr("times", 1);
        plus = fields.numberOr("plus", 0);
        radius = fields.has("radius") ? fields.numberFrom(0, "radius") : null;
        distance = fields.has("distance") ? fields.number("distance") : null;
        content = fields.object("content", Parts::read);
    }

    @Override
    public void paint(Graphics2D g, StyleInput input) {
        paint(g, input, UNLIMITED);
    }

    @Override
    public void paint(Graphics2D g, StyleInput input, Size room) {
        double degrees = angle.applyAsDouble(input);
        double turn = Math.toRadians((Double.isFinite(degrees) ? degrees * times.applyAsDouble(input) : 0)
                + plus.applyAsDouble(input));
        if (distance == null) {
            g.rotate(turn);
        } else {
            double far = distance.applyAsDouble(input);
            g.translate(Math.sin(turn) * far, -Math.cos(turn) * far);
        }
        if (radius != null) {
            double half = Math.min(room.width(), room.height()) / 2;
            double scale = Double.isFinite(half) ? half * radius.applyAsDouble(input) : 0;
            g.scale(scale, scale);
        }
        content.paint(g, input);
    }
}
