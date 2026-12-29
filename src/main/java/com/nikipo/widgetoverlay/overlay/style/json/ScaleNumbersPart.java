package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.style.Lettering;
import com.nikipo.widgetoverlay.overlay.style.Limits;
import com.nikipo.widgetoverlay.overlay.style.NumberReading;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;
import com.nikipo.widgetoverlay.overlay.widget.WidgetStyle.Size;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;
import java.util.function.ToIntFunction;

/**
 * The numbers of a scale from the minimum to the maximum in one line, for example below a bar. The outer ones line up
 * with the ends of the room, or stick out by the part "inset" of their width. It suits all widgets with a level scale that stands still.
 *
 * <p>Fields: "divisions", the number of parts between the numbers; "width", or the room around it if left out;
 * "font", "spacing", "size" and "color".
 */
final class ScaleNumbersPart implements Part {

    private static final int MOST = 100;

    private final Limits limits;
    private final ToIntFunction<StyleInput> divisions;
    private final ToDoubleFunction<StyleInput> width;
    private final double inset;
    private final boolean exact;
    private final Typeface typeface;
    private final ToDoubleFunction<StyleInput> size;
    private final Function<StyleInput, Color> color;

    ScaleNumbersPart(Fields fields) {
        limits = fields.limits();
        divisions = fields.count("divisions", MOST);
        width = fields.numberOr("width", Double.NaN);
        inset = fields.has("inset") ? fields.constant("inset") : 0;
        // Two decimals if they are needed, instead of at most one.
        exact = fields.has("exact") && fields.flag("exact");
        typeface = Typeface.read(fields);
        size = fields.numberFrom(1, "size");
        color = fields.color("color");
    }

    private Lettering lettering(StyleInput input) {
        return typeface.of(input, size.applyAsDouble(input));
    }

    @Override
    public Size size(StyleInput input) {
        return size(input, UNLIMITED);
    }

    @Override
    public Size size(StyleInput input, Size room) {
        double wanted = width.applyAsDouble(input);
        double length = !Double.isNaN(wanted) ? wanted : Double.isFinite(room.width()) ? room.width() : 0;
        return new Size(length, lettering(input).capitalHeight());
    }

    @Override
    public void paint(Graphics2D g, StyleInput input) {
        paint(g, input, UNLIMITED);
    }

    @Override
    public void paint(Graphics2D g, StyleInput input, Size room) {
        Lettering letters = lettering(input);
        Size area = size(input, room);
        int parts = divisions.applyAsInt(input);
        for (int i = 0; i <= parts; i++) {
            double fraction = (double) i / parts;
            double value = limits.valueAt(input, fraction);
            String number =
                    exact ? Limits.number(value) : NumberReading.format(value, value == Math.rint(value) ? 0 : 1);
            letters.draw(g, number, fraction * area.width()
                    - (inset + (1 - 2 * inset) * fraction) * letters.width(number), area.height(),
                    color.apply(input));
        }
    }
}
