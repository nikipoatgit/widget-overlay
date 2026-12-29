package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.style.Lettering;
import com.nikipo.widgetoverlay.overlay.style.Limits;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;
import java.util.function.ToIntFunction;

/**
 * Upright numbers spread evenly along an arc around the place of the part, from one end of the scale to the other
 * or from 0 to the number "to". It suits every round scale without ticks; {@link DialScalePart} has numbers at
 * round values instead.
 *
 * <p>"divisions" is the number of steps between the numbers, "skip" leaves out the first ones, and "radius" is
 * where their middles are. "start" and "sweep" are angles; 0 is up and 90 is right.
 */
final class DialNumbersPart implements Part {

    private static final int MOST = 100;

    private final ToDoubleFunction<StyleInput> to;
    private final Limits limits;
    private final ToIntFunction<StyleInput> divisions;
    private final int skip;
    private final ToDoubleFunction<StyleInput> radius;
    private final ToDoubleFunction<StyleInput> start;
    private final ToDoubleFunction<StyleInput> sweep;
    private final ToDoubleFunction<StyleInput> room;
    private final double outwards;
    private final Typeface typeface;
    private final ToDoubleFunction<StyleInput> size;
    private final Function<StyleInput, Color> color;

    DialNumbersPart(Fields fields) {
        to = fields.has("to") ? fields.number("to") : null;
        limits = to == null ? fields.limits() : null;
        divisions = fields.count("divisions", MOST);
        skip = fields.has("skip") ? (int) Math.max(0, fields.constant("skip")) : 0;
        radius = fields.number("radius");
        start = fields.number("start");
        sweep = fields.number("sweep");
        // The largest width. Wider numbers get smaller.
        room = fields.numberOr("room", Double.POSITIVE_INFINITY);
        // Where numbers wider than twice this move further out at the sides, so the gap to an arc inside them looks
        // the same everywhere.
        outwards = fields.has("outwards") ? fields.constant("outwards") : Double.NaN;
        typeface = Typeface.read(fields);
        size = fields.numberFrom(1, "size");
        color = fields.color("color");
    }

    @Override
    public void paint(Graphics2D g, StyleInput input) {
        int parts = divisions.applyAsInt(input);
        Lettering lettering = typeface.of(input, size.applyAsDouble(input));
        double distance = radius.applyAsDouble(input);
        for (int i = skip; i <= parts; i++) {
            double part = (double) i / parts;
            double angle = start.applyAsDouble(input) + sweep.applyAsDouble(input) * part;
            String text = to == null ? limits.numberAt(input, part) : Limits.number(to.applyAsDouble(input) * part);
            Lettering fitted = lettering.fitting(text, room.applyAsDouble(input));
            double away = Double.isNaN(outwards) ? distance : distance
                    + Math.abs(Math.sin(Math.toRadians(angle))) * (fitted.width(text) / 2 - outwards);
            fitted.drawCentered(g, text, RingSegmentsPart.x(angle, away), RingSegmentsPart.y(angle, away),
                    color.apply(input));
        }
    }
}
