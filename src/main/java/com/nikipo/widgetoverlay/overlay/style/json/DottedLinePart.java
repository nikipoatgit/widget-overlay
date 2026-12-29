package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.widget.StyleInput;
import com.nikipo.widgetoverlay.overlay.widget.WidgetStyle.Size;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;

/**
 * Small dots that lead the eye from a label to its value, for rows of data. They have the "size" and stand every
 * "distance" from the left, so they do not move when the value gets longer. "after" is the space that stays free
 * at the right end.
 */
final class DottedLinePart extends SizedPart {

    private static final double LONGEST = 10_000;

    private final ToDoubleFunction<StyleInput> size;
    private final ToDoubleFunction<StyleInput> distance;
    private final double after;
    private final Function<StyleInput, Color> color;

    DottedLinePart(Fields fields) {
        super(fields);
        size = fields.numberFrom(0, "size");
        distance = fields.numberFrom(1, "distance");
        after = fields.has("after") ? fields.constant("after") : 0;
        color = fields.color("color");
    }

    @Override
    void paintArea(Graphics2D g, StyleInput input, Size area) {
        double dot = size.applyAsDouble(input);
        double end = Math.min(LONGEST, area.width() - after);
        g.setColor(color.apply(input));
        for (double x = dot / 2; x + dot / 2 <= end; x += distance.applyAsDouble(input)) {
            g.fill(new Ellipse2D.Double(x - dot / 2, (area.height() - dot) / 2, dot, dot));
        }
    }
}
