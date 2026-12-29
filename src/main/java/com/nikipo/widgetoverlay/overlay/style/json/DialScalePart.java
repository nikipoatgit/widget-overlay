package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.style.Drawing;
import com.nikipo.widgetoverlay.overlay.style.Lettering;
import com.nikipo.widgetoverlay.overlay.style.Limits;
import com.nikipo.widgetoverlay.overlay.style.NumberReading;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

/**
 * Printed ticks and numbers of a dial around a point, for instruments with a needle. "ranges" adds coloured ranges on
 * the rim, see {@link DialRanges}. With "signs" false the numbers below zero have no minus, as on climb dials.
 */
final class DialScalePart implements Part {

    private static final double LONG_TICK = 15;
    private static final double SHORT_TICK = 8;
    private static final double GAP = 4;
    /** More numbers than this would run into each other. */
    private static final int MOST_NUMBERS = 13;

    private final Limits limits;
    private final ToDoubleFunction<StyleInput> radius;
    private final double start;
    private final double sweep;
    private final Function<StyleInput, Color> color;
    private final ToDoubleFunction<StyleInput> step;
    private final ToDoubleFunction<StyleInput> divisions;
    private final ToDoubleFunction<StyleInput> tickWidth;
    private final Predicate<StyleInput> numbers;
    private final ToDoubleFunction<StyleInput> numberSize;
    private final Function<StyleInput, String> font;
    private final DialRanges ranges;
    private final boolean signs;

    DialScalePart(Fields fields) {
        limits = fields.limits();
        radius = fields.number("radius");
        start = fields.constant("start");
        sweep = fields.constant("sweep");
        color = fields.color("color");
        step = fields.numberFrom(0.001, "step");
        divisions = fields.numberFrom(1, "divisions");
        tickWidth = fields.number("tickWidth");
        numbers = fields.condition("numbers");
        numberSize = fields.number("numberSize");
        font = fields.choice("font", Fields.FONTS);
        ranges = fields.has("ranges") ? fields.object("ranges", DialRanges::read) : null;
        signs = !fields.has("signs") || fields.flag("signs");
    }

    @Override
    public void paint(Graphics2D g, StyleInput input) {
        double outer = radius.applyAsDouble(input);
        if (ranges != null && ranges.when().test(input)) {
            ranges.paint(g, input, outer, start, sweep);
            outer -= ranges.width().applyAsDouble(input) + GAP;
        }
        double low = Math.min(limits.valueAt(input, 0), limits.valueAt(input, 1));
        double high = Math.max(limits.valueAt(input, 0), limits.valueAt(input, 1));
        double major = step.applyAsDouble(input);
        while ((high - low) / major > MOST_NUMBERS) {
            major *= 2;
        }
        int parts = (int) divisions.applyAsDouble(input);
        double minor = major / parts;
        double thickness = tickWidth.applyAsDouble(input);
        Color ink = color.apply(input);
        for (long i = (long) Math.ceil(low / minor - 0.001); i * minor <= high + minor * 0.001; i++) {
            double value = i * minor;
            double angle = start + sweep * limits.fraction(input, value);
            boolean numbered = i % parts == 0;
            Drawing.tick(g, angle, outer, outer - (numbered ? LONG_TICK : SHORT_TICK),
                    numbered ? thickness : thickness * 0.7, numbered ? ink : Drawing.faded(ink, 0.7));
            if (numbered && numbers.test(input)) {
                String text = NumberReading.format(signs ? value : Math.abs(value), major == Math.rint(major) ? 0 : 1);
                paintNumber(g, input, text, angle, outer - LONG_TICK - GAP, ink);
            }
        }
    }

    /** Puts the number as close to the tick as its shape allows. */
    private void paintNumber(Graphics2D g, StyleInput input, String text, double angle, double distance, Color ink) {
        Lettering lettering = Lettering.of(font.apply(input), numberSize.applyAsDouble(input));
        double x = Math.sin(Math.toRadians(angle));
        double y = -Math.cos(Math.toRadians(angle));
        double middle = distance - Math.abs(x) * lettering.width(text) / 2
                - Math.abs(y) * lettering.capitalHeight() / 2;
        lettering.drawCentered(g, text, x * middle, y * middle, ink);
    }
}
