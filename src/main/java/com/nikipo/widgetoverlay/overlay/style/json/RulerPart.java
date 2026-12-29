package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.style.Drawing;
import com.nikipo.widgetoverlay.overlay.style.Lettering;
import com.nikipo.widgetoverlay.overlay.style.Limits;
import com.nikipo.widgetoverlay.overlay.style.NumberReading;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;
import com.nikipo.widgetoverlay.overlay.widget.WidgetStyle.Size;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Line2D;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import java.util.stream.IntStream;

/**
 * Marks and numbers along a straight scale that stays in place, such as beside a bar. It begins at the place of the
 * part and goes to the right, or with "upright" its top is there and it goes up.
 *
 * <p>The scale is that of {@link StraightScale}. "divisions" puts marks at equal distances, or "at" gives them as
 * parts of the scale from 0 to 1. Around zero both count for each side, and "zero" adds a mark in the middle.
 * "main" is the line of a mark and "small" the one of all marks before the part "mainFrom". Suits level bars,
 * engine gauges and climb rates.
 */
final class RulerPart implements Part {

    private static final int MOST = 100;

    /** @param from distance of one end from the scale; to the right or down is positive */
    private record Line(ToDoubleFunction<StyleInput> from, ToDoubleFunction<StyleInput> to,
                        ToDoubleFunction<StyleInput> width) {

        static Line read(Fields fields) {
            return new Line(fields.number("from"), fields.number("to"), fields.numberFrom(0, "width"));
        }
    }

    /**
     * Beside the main marks.
     *
     * @param at     the end of the numbers of an upright scale, or the middle of level ones
     * @param room     for the width of a number, which shrinks if it is wider
     * @param decimals of all numbers, or -1 for one decimal only where it is needed
     * @param signed   whether numbers below zero have a minus
     * @param inside   whether the outer numbers of a level scale stay between its ends
     * @param exact    whether they have as many decimals as they need, up to two
     */
    private record Numbers(Predicate<StyleInput> when, ToDoubleFunction<StyleInput> at, Typeface typeface,
                           ToDoubleFunction<StyleInput> size, ToDoubleFunction<StyleInput> room, int decimals,
                           boolean signed, Function<StyleInput, Color> color, boolean inside, boolean exact) {

        static Numbers read(Fields fields) {
            return new Numbers(fields.condition("when"), fields.number("at"), Typeface.read(fields),
                    fields.numberFrom(1, "size"), fields.numberOr("room", Double.POSITIVE_INFINITY),
                    fields.has("decimals") ? (int) Math.max(0, Math.min(8, fields.constant("decimals"))) : -1,
                    fields.has("signed") && fields.flag("signed"), fields.color("color"),
                    fields.has("inside") && fields.flag("inside"), fields.has("exact") && fields.flag("exact"));
        }
    }

    /** One mark. @param place from 0 to 1 on the scale */
    private record Mark(double place, double value, boolean main) {
    }

    private final boolean upright;
    private final ToDoubleFunction<StyleInput> length;
    private final StraightScale scale;
    private final Limits limits;
    private final ToDoubleFunction<StyleInput> divisions;
    private final List<ToDoubleFunction<StyleInput>> at;
    private final boolean zero;
    private final double mainFrom;
    private final Line main;
    private final Line small;
    private final Line ends;
    private final Function<StyleInput, Color> color;
    private final Numbers numbers;

    RulerPart(Fields fields) {
        upright = fields.has("upright") && fields.flag("upright");
        // Left out, it is the room that the box around it offers.
        length = fields.has("length") ? fields.numberFrom(0, "length") : null;
        scale = StraightScale.read(fields);
        limits = fields.has("around") ? null : fields.limits();
        at = fields.has("at") ? fields.numbers("at") : List.of();
        divisions = fields.has("at") ? null : fields.numberFrom(0, "divisions");
        zero = fields.has("zero") && fields.flag("zero");
        mainFrom = fields.has("mainFrom") ? fields.constant("mainFrom") : 0;
        // Left out, there are only numbers.
        main = fields.has("main") ? fields.object("main", Line::read) : null;
        small = fields.has("small") ? fields.object("small", Line::read) : main;
        // The two outer marks.
        ends = fields.has("ends") ? fields.object("ends", Line::read) : main;
        color = main == null ? null : fields.color("color");
        numbers = fields.has("numbers") ? fields.object("numbers", Numbers::read) : null;
    }

    private List<Double> parts(StyleInput input) {
        if (divisions == null) {
            return at.stream().map(part -> part.applyAsDouble(input)).toList();
        }
        int count = (int) Math.min(MOST, divisions.applyAsDouble(input));
        return IntStream.rangeClosed(limits == null ? 1 : 0, count).mapToObj(i -> (double) i / Math.max(1, count))
                .toList();
    }

    private List<Mark> marks(StyleInput input) {
        List<Mark> marks = new ArrayList<>();
        if (scale instanceof StraightScale.Around around) {
            if (zero) {
                marks.add(new Mark(0.5, 0, true));
            }
            for (double part : parts(input)) {
                double value = part * around.end().applyAsDouble(input);
                double reach = around.reach(input, part) / 2;
                marks.add(new Mark(0.5 + reach, value, part >= mainFrom));
                marks.add(new Mark(0.5 - reach, numbers != null && numbers.signed ? -value : value, part >= mainFrom));
            }
        } else {
            parts(input).forEach(part -> marks.add(new Mark(part, limits.valueAt(input, part), part >= mainFrom)));
        }
        return marks;
    }

    @Override
    public void paint(Graphics2D g, StyleInput input) {
        paint(g, input, POINT);
    }

    @Override
    public void paint(Graphics2D g, StyleInput input, Size room) {
        double whole = length != null ? length.applyAsDouble(input) : upright ? room.height() : room.width();
        for (Mark mark : marks(input)) {
            double place = whole * (upright ? 1 - mark.place : mark.place);
            boolean outer = mark.place <= 0 || mark.place >= 1;
            Line line = !mark.main ? small : outer ? ends : main;
            if (line != null) {
                double from = line.from.applyAsDouble(input);
                double to = line.to.applyAsDouble(input);
                Drawing.line(g, upright ? new Line2D.Double(from, place, to, place)
                        : new Line2D.Double(place, from, place, to), color.apply(input),
                        line.width.applyAsDouble(input));
            }
            if (mark.main && numbers != null && numbers.when.test(input)) {
                paintNumber(g, input, mark.value, place, whole);
            }
        }
    }

    private void paintNumber(Graphics2D g, StyleInput input, double value, double place, double whole) {
        int decimals = numbers.decimals >= 0 ? numbers.decimals : value == Math.rint(value) ? 0 : 1;
        String text = numbers.exact ? Limits.number(value) : NumberReading.format(value, decimals);
        Lettering lettering = numbers.typeface.of(input, numbers.size.applyAsDouble(input))
                .fitting(text, numbers.room.applyAsDouble(input));
        double beside = numbers.at.applyAsDouble(input);
        double left = upright ? beside - lettering.width(text) : place - lettering.width(text) / 2;
        if (numbers.inside && !upright) {
            left = Math.max(0, Math.min(whole - lettering.width(text), left));
        }
        double middle = upright ? place : beside;
        lettering.draw(g, text, left, middle + lettering.capitalHeight() / 2, numbers.color.apply(input));
    }
}
