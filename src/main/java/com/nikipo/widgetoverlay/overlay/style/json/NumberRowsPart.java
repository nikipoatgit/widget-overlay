package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.style.Drawing;
import com.nikipo.widgetoverlay.overlay.style.Lettering;
import com.nikipo.widgetoverlay.overlay.style.Limits;
import com.nikipo.widgetoverlay.overlay.style.NumberReading;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;
import com.nikipo.widgetoverlay.overlay.widget.WidgetStyle.Size;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;
import java.util.function.ToIntFunction;

/**
 * Rows of numbers that scroll with the value past a box in the middle, such as a timing tower or a wheel. They fade
 * out before they reach the box and the ends. It suits single numbers in tall widgets.
 *
 * <p>Fields: "content", the box in the middle, usually with the value; "rows" above and below it, "rowHeight",
 * "step" from row to row, "font", "size" and "color" of the numbers, and "lines" between the rows with "color",
 * "width" and "inset", the space at both sides. It is as wide as the room around it.
 */
final class NumberRowsPart implements Part {

    private static final int MOST_ROWS = 50;
    /** Length of the way on which numbers and lines disappear. */
    private static final double FADE = 8;

    private record Lines(Function<StyleInput, Color> color, double width, double inset) {

        static Lines read(Fields fields) {
            return new Lines(fields.color("color"), fields.constant("width"), fields.constant("inset"));
        }
    }

    private final NumberReading reading;
    private final Part content;
    private final ToIntFunction<StyleInput> rows;
    private final ToDoubleFunction<StyleInput> rowHeight;
    private final ToDoubleFunction<StyleInput> step;
    private final Typeface typeface;
    private final ToDoubleFunction<StyleInput> numberSize;
    private final Function<StyleInput, Color> color;
    private final Lines lines;

    NumberRowsPart(Fields fields) {
        reading = fields.numberReading();
        content = fields.object("content", Parts::read);
        rows = fields.count("rows", MOST_ROWS);
        rowHeight = fields.numberFrom(4, "rowHeight");
        step = fields.numberFrom(0.001, "step");
        typeface = Typeface.read(fields);
        numberSize = fields.numberFrom(1, "size");
        color = fields.color("color");
        lines = fields.object("lines", Lines::read);
    }

    /** Height of the rows on one side of the box. */
    private double wing(StyleInput input) {
        return rows.applyAsInt(input) * rowHeight.applyAsDouble(input);
    }

    @Override
    public Size size(StyleInput input) {
        return size(input, UNLIMITED);
    }

    @Override
    public Size size(StyleInput input, Size room) {
        Size box = content.size(input, along(room));
        return new Size(Double.isFinite(room.width()) ? room.width() : box.width(), box.height() + 2 * wing(input));
    }

    /** The box may fill the width, but its height is its own. */
    private static Size along(Size room) {
        return new Size(room.width(), Double.POSITIVE_INFINITY);
    }

    @Override
    public void paint(Graphics2D g, StyleInput input) {
        paint(g, input, UNLIMITED);
    }

    @Override
    public void paint(Graphics2D g, StyleInput input, Size room) {
        double box = content.size(input, along(room)).height();
        if (Double.isFinite(reading.value(input))) {
            Graphics2D rows = (Graphics2D) g.create();
            Size size = size(input, room);
            rows.clip(new Rectangle2D.Double(0, 0, size.width(), size.height()));
            paintRows(rows, input, size.width(), box);
            rows.dispose();
        }
        g.translate(0, wing(input));
        content.paint(g, input, along(room));
    }

    private void paintRows(Graphics2D g, StyleInput input, double width, double box) {
        double value = reading.value(input);
        double distance = step.applyAsDouble(input);
        double height = rowHeight.applyAsDouble(input);
        double wing = wing(input);
        double middle = wing + box / 2;
        Lettering font = typeface.of(input, numberSize.applyAsDouble(input));
        long first = (long) Math.floor(value / distance - middle / height);
        long last = (long) Math.ceil(value / distance + middle / height);
        for (long i = first; i <= last; i++) {
            double y = middle + (value / distance - i) * height;
            double line = y - height / 2;
            g.setColor(Drawing.faded(lines.color.apply(input), visible(line - middle, lines.width, box, wing)));
            g.fill(new Rectangle2D.Double(lines.inset, line - lines.width / 2, width - 2 * lines.inset, lines.width));
            // Speeds have no numbers below zero, but the empty rows still show the end of the scale.
            if (i >= 0 || value < 0) {
                font.drawCentered(g, Limits.number(i * distance), width / 2, y, Drawing.faded(color.apply(input),
                        visible(y - middle, font.capitalHeight() / 2, box, wing)));
            }
        }
    }

    /** From 0 to 1, how much of something is seen at a distance from the middle. */
    private static double visible(double distance, double halfHeight, double box, double wing) {
        double inner = Math.abs(distance) - box / 2;
        double outer = wing - inner;
        return Math.max(0, Math.min(1, (Math.min(inner, outer) - halfHeight) / FADE));
    }
}
