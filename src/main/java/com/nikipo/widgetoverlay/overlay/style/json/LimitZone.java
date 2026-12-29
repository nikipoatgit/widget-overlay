package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.style.Drawing;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;

import java.awt.Color;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;

/**
 * The last segments of a scale in another colour, such as the red range of a rev counter.
 *
 * @param from where it begins
 * @param of   the end of the scale that "from" is measured on, 100 for percent
 */
record LimitZone(ToDoubleFunction<StyleInput> from, ToDoubleFunction<StyleInput> of,
                 Function<StyleInput, Color> color) {

    private static final double UNLIT = 0.5;

    static LimitZone read(Fields fields) {
        return new LimitZone(fields.number("from"), fields.numberOr("of", 100), fields.color("color"));
    }

    boolean contains(StyleInput input, int index, int count) {
        return (index + 0.5) / count * of.applyAsDouble(input) > from.applyAsDouble(input);
    }

    Color lit(StyleInput input) {
        return color.apply(input);
    }

    Color unlit(StyleInput input) {
        return Drawing.faded(lit(input), UNLIT);
    }
}
