package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.widget.StyleInput;
import com.nikipo.widgetoverlay.overlay.widget.WidgetStyle.Size;

import java.awt.Graphics2D;
import java.util.function.ToDoubleFunction;

/**
 * Moves another part along an arc to the value, such as a dot at the end of a filled arc. It is {@link AtValuePart}
 * for round gauges: "radius", "start" and "sweep" are those of the arc, and the field "content" is the part, which
 * stays upright with its middle on the arc. It is hidden without a value.
 */
final class OnArcPart implements Part {

    private final ValueRange range;
    private final ToDoubleFunction<StyleInput> radius;
    private final ToDoubleFunction<StyleInput> start;
    private final ToDoubleFunction<StyleInput> sweep;
    private final Part content;

    OnArcPart(Fields fields) {
        range = ValueRange.read(fields);
        radius = fields.number("radius");
        start = fields.number("start");
        sweep = fields.number("sweep");
        content = fields.object("content", Parts::read);
    }

    @Override
    public void paint(Graphics2D g, StyleInput input) {
        if (!range.known(input)) {
            return;
        }
        double angle = Math.toRadians(start.applyAsDouble(input) + sweep.applyAsDouble(input) * range.end(input));
        double distance = radius.applyAsDouble(input);
        Size size = content.size(input);
        g.translate(distance * Math.sin(angle) - size.width() / 2, -distance * Math.cos(angle) - size.height() / 2);
        content.paint(g, input);
    }
}
