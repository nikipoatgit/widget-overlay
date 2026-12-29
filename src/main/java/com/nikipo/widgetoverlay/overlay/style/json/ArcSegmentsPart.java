package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.style.Drawing;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;
import java.util.function.ToIntFunction;

/**
 * Curved cells along an arc around the place of the part, for things that run empty such as a battery. They light up
 * with "color" to the value, and the rest has the colour "track". The last lit cell is only partly full, so that
 * small changes are visible. "count" is the number of cells and "gap" the room between them in the unit of the
 * widget. "radius", "start", "sweep" and "width" are those of the part "arc". One cell makes a smooth ring, also for
 * speeds and, with "fromZero", for climb rates. With "wholeTrack" the unlit colour goes on below the lit one.
 * "zeroMark" is how far a short line sticks out inwards where the lit part starts.
 */
final class ArcSegmentsPart implements Part {

    private static final int MOST = 200;
    /** Many cells on a short arc get smaller gaps than wanted, unless the file says otherwise. */
    private static final double MOST_GAP = 0.6;
    private static final double ZERO_WIDTH = 3;

    private final ValueRange range;
    private final ToIntFunction<StyleInput> count;
    private final ToDoubleFunction<StyleInput> gap;
    private final ToDoubleFunction<StyleInput> radius;
    private final ToDoubleFunction<StyleInput> start;
    private final ToDoubleFunction<StyleInput> sweep;
    private final ToDoubleFunction<StyleInput> width;
    private final Function<StyleInput, Color> color;
    private final Function<StyleInput, Color> track;
    private final double mostGap;
    private final boolean wholeTrack;
    private final double zeroMark;

    ArcSegmentsPart(Fields fields) {
        range = ValueRange.read(fields);
        count = fields.count("count", MOST);
        gap = fields.number("gap");
        radius = fields.numberFrom(1, "radius");
        start = fields.number("start");
        sweep = fields.number("sweep");
        width = fields.numberFrom(0, "width");
        color = fields.color("color");
        track = fields.color("track");
        mostGap = fields.has("mostGap") ? fields.opacity("mostGap") : MOST_GAP;
        wholeTrack = fields.has("wholeTrack") && fields.flag("wholeTrack");
        zeroMark = fields.has("zeroMark") ? fields.constant("zeroMark") : 0;
    }

    @Override
    public void paint(Graphics2D g, StyleInput input) {
        int cells = count.applyAsInt(input);
        double distance = radius.applyAsDouble(input);
        double whole = sweep.applyAsDouble(input);
        double space = Math.min(Math.toDegrees(gap.applyAsDouble(input) / distance), mostGap * whole / cells);
        double length = (whole - space * (cells - 1)) / cells;
        double thickness = width.applyAsDouble(input);
        for (int i = 0; i < cells; i++) {
            double from = start.applyAsDouble(input) + i * (length + space);
            // Which part of the cell is lit.
            double low = Math.max(0, Math.min(1, range.low(input) * cells - i));
            double high = Math.max(low, Math.min(1, range.high(input) * cells - i));
            if (wholeTrack) {
                paintArc(g, distance, from, length, thickness, track.apply(input));
            } else {
                paintArc(g, distance, from, length * low, thickness, track.apply(input));
                paintArc(g, distance, from + length * high, length * (1 - high), thickness, track.apply(input));
            }
            paintArc(g, distance, from + length * low, length * (high - low), thickness, color.apply(input));
        }
        if (zeroMark > 0) {
            Drawing.tick(g, start.applyAsDouble(input) + whole * range.start(input),
                    distance - thickness / 2 - zeroMark, distance + thickness / 2, ZERO_WIDTH, color.apply(input));
        }
    }

    private static void paintArc(Graphics2D g, double radius, double from, double length, double thickness,
                                 Color ink) {
        if (length > 0) {
            Drawing.arc(g, radius, from, length, thickness, BasicStroke.CAP_BUTT, ink);
        }
    }
}
