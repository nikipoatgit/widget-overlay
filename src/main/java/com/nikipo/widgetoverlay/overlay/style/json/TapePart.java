package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.style.Drawing;
import com.nikipo.widgetoverlay.overlay.style.Lettering;
import com.nikipo.widgetoverlay.overlay.style.NumberReading;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

/**
 * An upright scale that moves with the value, so that the value is always at the place of the part. The marks
 * stand on a line through that point, and the numbers left of them. A mirrored group turns the sides around.
 */
final class TapePart implements Part {

    /** Closer numbers cannot be read. */
    private static final double LEAST_DISTANCE = 34;
    private static final double NUMBER_GAP = 11;
    /** Part of the height at each end that fades out. */
    private static final double FADE = 0.16;
    private static final double LIMIT_WIDTH = 7;

    /** A strip beside the scale above a value. */
    private record Limit(Predicate<StyleInput> when, ToDoubleFunction<StyleInput> value,
                         Function<StyleInput, Color> color) {

        static Limit read(Fields fields) {
            return new Limit(fields.condition("when"), fields.number("value"), fields.color("color"));
        }
    }

    private final NumberReading reading;
    private final ToDoubleFunction<StyleInput> height;
    private final ToDoubleFunction<StyleInput> range;
    private final ToDoubleFunction<StyleInput> step;
    private final ToDoubleFunction<StyleInput> divisions;
    private final Predicate<StyleInput> belowZero;
    private final double tick;
    private final double free;
    private final Function<StyleInput, String> font;
    private final ToDoubleFunction<StyleInput> numberSize;
    private final Function<StyleInput, Color> color;
    private final Limit limit;

    TapePart(Fields fields) {
        reading = fields.numberReading();
        height = fields.numberFrom(1, "height");
        range = fields.numberFrom(0.001, "range");
        step = fields.numberFrom(0.001, "step");
        divisions = fields.numberFrom(1, "divisions");
        belowZero = fields.condition("belowZero");
        tick = fields.constant("tick");
        // Height of the box in the middle, which numbers must not touch.
        free = fields.constant("free");
        font = fields.choice("font", Fields.FONTS);
        numberSize = fields.number("numberSize");
        color = fields.color("color");
        limit = fields.object("limit", Limit::read);
    }

    @Override
    public void paint(Graphics2D g, StyleInput input) {
        double value = reading.value(input);
        if (!Double.isFinite(value)) {
            return;
        }
        double length = height.applyAsDouble(input);
        double visible = range.applyAsDouble(input);
        double unitsPerValue = length / visible;
        // Wide ranges get fewer numbers instead of unreadable ones.
        double major = step.applyAsDouble(input);
        while (major * unitsPerValue < LEAST_DISTANCE) {
            major *= 2;
        }
        int parts = (int) divisions.applyAsDouble(input);
        double minor = major / parts;
        Lettering lettering = Lettering.of(font.apply(input), numberSize.applyAsDouble(input));
        long first = (long) Math.ceil((value - visible / 2) / minor);
        long last = (long) Math.floor((value + visible / 2) / minor);
        if (!belowZero.test(input)) {
            first = Math.max(0, first);
        }
        for (long i = first; i <= last; i++) {
            double y = (value - i * minor) * unitsPerValue;
            boolean numbered = i % parts == 0;
            Color ink = Drawing.faded(color.apply(input),
                    Math.min(1, (length / 2 - Math.abs(y)) / (FADE * length)));
            Drawing.line(g, new Line2D.Double(-1, y, numbered ? -tick : -tick / 2, y), ink, numbered ? 3 : 2);
            if (numbered && Math.abs(y) > (free + lettering.capitalHeight()) / 2 + 5) {
                String text = NumberReading.format(i * minor, major == Math.rint(major) ? 0 : 1);
                lettering.draw(g, text, -tick - NUMBER_GAP - lettering.width(text),
                        y + lettering.capitalHeight() / 2, ink);
            }
        }
        if (limit.when.test(input)) {
            double y = Math.min(length / 2, (value - limit.value.applyAsDouble(input)) * unitsPerValue);
            if (y > -length / 2) {
                g.setColor(limit.color.apply(input));
                g.fill(new Rectangle2D.Double(-LIMIT_WIDTH, -length / 2, LIMIT_WIDTH, y + length / 2));
            }
        }
    }
}
