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
 * A straight scale of numbers that moves with the value, so that the value is always at the place of the part.
 * A level one has its marks above a line through that point, an upright one left of it. A mirrored group turns
 * the sides around. Use {@link TapePart} for the kind with a coloured limit.
 */
final class SlidingScalePart implements Part {

    private static final int MOST_DIVISIONS = 100;
    private static final double LONGEST = 10_000;
    /** Further from zero, marks cannot be counted exactly. */
    private static final double MOST_MARKS = 1e12;

    /**
     * @param at   from the line to the near edge of the number, on the other side of the marks if negative
     * @param free room around the value that numbers must not touch, on each side
     * @param over length of the way on which numbers disappear before that room
     */
    private record Numbers(Predicate<StyleInput> when, double at, Function<StyleInput, String> font,
                           ToDoubleFunction<StyleInput> size, double free, double over) {

        static Numbers read(Fields fields) {
            return new Numbers(fields.condition("when"), fields.constant("at"), fields.choice("font", Fields.FONTS),
                    fields.numberFrom(1, "size"), fields.has("free") ? fields.constant("free") : 0,
                    fields.has("over") ? fields.constant("over") : 0);
        }

        double opacity(double distance, double halfText) {
            double room = distance - free - halfText;
            return free == 0 || room >= over ? 1 : room <= 0 ? 0 : room / over;
        }
    }

    private final NumberReading reading;
    private final boolean upright;
    private final ToDoubleFunction<StyleInput> length;
    private final ToDoubleFunction<StyleInput> range;
    private final ToDoubleFunction<StyleInput> step;
    private final ToDoubleFunction<StyleInput> divisions;
    private final ToDoubleFunction<StyleInput> leastDistance;
    private final ToDoubleFunction<StyleInput> lowest;
    private final Predicate<StyleInput> belowZero;
    private final ToDoubleFunction<StyleInput> tick;
    private final double smallTick;
    private final ToDoubleFunction<StyleInput> tickWidth;
    private final boolean roundEnds;
    private final double fade;
    private final double fadeOfHalf;
    private final Function<StyleInput, Color> color;
    private final Numbers numbers;

    SlidingScalePart(Fields fields) {
        reading = fields.numberReading();
        upright = fields.flag("upright");
        length = fields.numberFrom(1, "length");
        range = fields.numberFrom(0.001, "range");
        step = fields.numberFrom(0.001, "step");
        divisions = fields.numberFrom(1, "divisions");
        // Between numbers. Wide ranges get fewer numbers instead of unreadable ones.
        leastDistance = fields.numberFrom(4, "leastDistance");
        lowest = fields.numberOr("lowest", Double.NEGATIVE_INFINITY);
        belowZero = fields.condition("belowZero");
        tick = fields.number("tick");
        // Compared to the others.
        smallTick = fields.constant("smallTick");
        tickWidth = fields.numberFrom(0, "tickWidth");
        roundEnds = fields.has("roundEnds") && fields.flag("roundEnds");
        // Part of the length at each end that fades out, or part of the half of it.
        fadeOfHalf = fields.has("fadeOfHalf") ? fields.opacity("fadeOfHalf") : 0;
        fade = fadeOfHalf == 0 ? fields.opacity("fade") : 0;
        color = fields.color("color");
        numbers = fields.object("numbers", Numbers::read);
    }

    @Override
    public void paint(Graphics2D g, StyleInput input) {
        double value = reading.value(input);
        if (!Double.isFinite(value)) {
            return;
        }
        double half = Math.min(LONGEST, length.applyAsDouble(input)) / 2;
        double visible = range.applyAsDouble(input);
        double unitsPerValue = 2 * half / visible;
        double major = step.applyAsDouble(input);
        while (major * unitsPerValue < leastDistance.applyAsDouble(input)) {
            major *= 2;
        }
        int parts = (int) Math.min(MOST_DIVISIONS, divisions.applyAsDouble(input));
        double minor = major / parts;
        if (Math.abs(value / minor) > MOST_MARKS) {
            return;
        }
        Lettering lettering = Lettering.of(numbers.font.apply(input), numbers.size.applyAsDouble(input));
        double bottom = Math.max(lowest.applyAsDouble(input), belowZero.test(input) ? Double.NEGATIVE_INFINITY : 0);
        long first = (long) Math.ceil(Math.max(bottom, value - visible / 2) / minor);
        long last = (long) Math.floor((value + visible / 2) / minor);
        for (long i = first; i <= last; i++) {
            double place = (i * minor - value) * unitsPerValue;
            boolean numbered = i % parts == 0;
            Color ink = Drawing.faded(color.apply(input), opacity(place, half));
            paintTick(g, input, place, tick.applyAsDouble(input) * (numbered ? 1 : smallTick), ink);
            if (numbered && numbers.when.test(input)) {
                String text = NumberReading.format(i * minor, major == Math.rint(major) ? 0 : 1);
                double halfText = (upright ? lettering.capitalHeight() : lettering.width(text)) / 2;
                double strength = numbers.opacity(Math.abs(place), halfText);
                if (strength > 0) {
                    paintNumber(g, lettering, text, place, Drawing.faded(ink, strength));
                }
            }
        }
    }

    private double opacity(double place, double half) {
        // Two ways, because the last digit of the result decides about the last step of a colour.
        double toEnd = fade == 0 ? half - Math.abs(place) : Math.min(half + place, 2 * half - (half + place));
        double way = fade == 0 ? fadeOfHalf * half : 2 * half * fade;
        return way == 0 ? 1 : Math.max(0, Math.min(1, toEnd / way));
    }

    private void paintTick(Graphics2D g, StyleInput input, double place, double size, Color ink) {
        double width = tickWidth.applyAsDouble(input);
        if (roundEnds) {
            Drawing.line(g, upright ? new Line2D.Double(0, -place, -size, -place)
                    : new Line2D.Double(place, 0, place, -size), ink, width);
        } else {
            g.setColor(ink);
            g.fill(upright ? new Rectangle2D.Double(-size, -place - width / 2, size, width)
                    : new Rectangle2D.Double(place - width / 2, -size, width, size));
        }
    }

    private void paintNumber(Graphics2D g, Lettering lettering, String text, double place, Color ink) {
        double height = lettering.capitalHeight();
        if (upright) {
            lettering.draw(g, text, numbers.at >= 0 ? -numbers.at - lettering.width(text) : -numbers.at,
                    -place + height / 2, ink);
        } else {
            lettering.drawCentered(g, text, place, numbers.at >= 0 ? -numbers.at - height / 2
                    : -numbers.at + height / 2, ink);
        }
    }
}
