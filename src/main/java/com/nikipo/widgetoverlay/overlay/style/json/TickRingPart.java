package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.style.Drawing;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;
import java.util.function.ToIntFunction;

/**
 * A number of ticks spread evenly from "start" over "sweep" around a point, for dials without numbers and for rings
 * that light up. They reach inwards from "radius" by "length". With "first", the length of the first tick, they
 * grow like on a volume dial. "ends" gives the two outer ticks a length and width of their own. With "lit", the
 * ticks up to the value have this colour.
 */
final class TickRingPart implements Part {

    private static final int MOST = 200;

    private record Ends(double length, double width) {

        static Ends read(Fields fields) {
            return new Ends(fields.constant("length"), fields.constant("width"));
        }
    }

    private final ToIntFunction<StyleInput> count;
    private final ToDoubleFunction<StyleInput> radius;
    private final double start;
    private final double sweep;
    private final double first;
    private final double length;
    private final ToDoubleFunction<StyleInput> width;
    private final Ends ends;
    private final Function<StyleInput, Color> color;
    private final Function<StyleInput, Color> lit;
    private final ValueRange range;

    TickRingPart(Fields fields) {
        count = fields.count("count", MOST);
        radius = fields.number("radius");
        start = fields.constant("start");
        sweep = fields.constant("sweep");
        length = fields.constant("length");
        first = fields.has("first") ? fields.constant("first") : length;
        width = fields.numberFrom(0, "width");
        ends = fields.has("ends") ? fields.object("ends", Ends::read) : null;
        color = fields.color("color");
        lit = fields.has("lit") ? fields.color("lit") : null;
        range = lit == null ? null : ValueRange.read(fields);
    }

    @Override
    public void paint(Graphics2D g, StyleInput input) {
        int last = count.applyAsInt(input) - 1;
        double outer = radius.applyAsDouble(input);
        double level = lit == null ? 0 : range.end(input);
        for (int i = 0; i <= last; i++) {
            double part = last == 0 ? 0 : (double) i / last;
            boolean end = ends != null && (i == 0 || i == last);
            boolean reached = level > 0 && part <= level + 0.001;
            Drawing.tick(g, start + sweep * part, outer,
                    outer - (end ? ends.length : first + (length - first) * part),
                    end ? ends.width : width.applyAsDouble(input), (reached ? lit : color).apply(input));
        }
    }
}
