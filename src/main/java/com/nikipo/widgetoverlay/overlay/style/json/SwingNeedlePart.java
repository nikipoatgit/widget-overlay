package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.style.Drawing;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Line2D;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;

/**
 * A needle in front of an upright scale that swings around a point far beside it. The place of the part is the top of
 * the scale. The tip is at "from", where it points at the value of the {@link ValueRange}, and the visible part of the
 * needle ends at "to" on its way to "pivot". Suits vertical speeds and flat edge meters. It is hidden without a value.
 */
final class SwingNeedlePart implements Part {

    private final ValueRange range;
    private final ToDoubleFunction<StyleInput> length;
    private final double from;
    private final double to;
    private final double pivot;
    private final ToDoubleFunction<StyleInput> width;
    private final Function<StyleInput, Color> color;

    SwingNeedlePart(Fields fields) {
        range = ValueRange.read(fields);
        length = fields.numberFrom(0, "length");
        from = fields.constant("from");
        to = fields.constant("to");
        pivot = fields.constant("pivot");
        if (pivot == from) {
            throw fields.error("pivot", "must not be at \"from\"");
        }
        width = fields.numberFrom(0, "width");
        color = fields.color("color");
    }

    @Override
    public void paint(Graphics2D g, StyleInput input) {
        if (range.known(input)) {
            double middle = length.applyAsDouble(input) / 2;
            double tip = middle * (1 - 2 * range.end(input));
            double end = tip * (pivot - to) / (pivot - from);
            Drawing.line(g, new Line2D.Double(from, middle + tip, to, middle + end), color.apply(input),
                    width.applyAsDouble(input));
        }
    }
}
