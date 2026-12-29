package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.style.Drawing;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

/**
 * Coloured arcs on the rim of a dial that show which part of the scale is normal and which needs care. Low values
 * need care with the colours of the group "levelColors", as for a battery, and high ones with those of "high", as
 * for a speed. Used by "dialScale", or on its own for dials without a printed scale.
 */
record DialRanges(Predicate<StyleInput> when, ToDoubleFunction<StyleInput> width,
                  BiFunction<StyleInput, Double, Color> colors) {

    private static final int PARTS = 100;

    static DialRanges read(Fields fields) {
        return new DialRanges(fields.condition("when"), fields.number("width"),
                fields.has("high") ? fields.object("high", DialRanges::high) : fields.levelColors());
    }

    /** On its own, just inside "radius". */
    static Part part(Fields fields) {
        DialRanges ranges = read(fields);
        ToDoubleFunction<StyleInput> radius = fields.number("radius");
        double start = fields.constant("start");
        double sweep = fields.constant("sweep");
        return (g, input) -> ranges.paint(g, input, radius.applyAsDouble(input), start, sweep);
    }

    private static BiFunction<StyleInput, Double, Color> high(Fields fields) {
        Function<StyleInput, Color> normal = fields.color("normal");
        Function<StyleInput, Color> caution = fields.color("caution");
        Function<StyleInput, Color> limit = fields.color("limit");
        // In percent of the scale.
        ToDoubleFunction<StyleInput> cautionFrom = fields.number("cautionFrom");
        ToDoubleFunction<StyleInput> limitFrom = fields.number("limitFrom");
        return (input, fraction) -> (fraction * 100 >= limitFrom.applyAsDouble(input) ? limit
                : fraction * 100 >= cautionFrom.applyAsDouble(input) ? caution : normal).apply(input);
    }

    /** Neighbouring parts of one colour are drawn as one arc. */
    void paint(Graphics2D g, StyleInput input, double radius, double start, double sweep) {
        double thickness = width.applyAsDouble(input);
        int from = 0;
        for (int i = 1; i <= PARTS; i++) {
            Color part = color(input, from);
            if (i == PARTS || !part.equals(color(input, i))) {
                Drawing.arc(g, radius - thickness / 2, start + sweep * from / PARTS, sweep * (i - from) / PARTS,
                        thickness, BasicStroke.CAP_BUTT, part);
                from = i;
            }
        }
    }

    private Color color(StyleInput input, int part) {
        return colors.apply(input, (part + 0.5) / PARTS);
    }
}
