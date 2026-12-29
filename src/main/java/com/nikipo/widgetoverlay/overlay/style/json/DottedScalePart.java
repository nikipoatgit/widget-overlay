package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.style.Drawing;
import com.nikipo.widgetoverlay.overlay.style.Lettering;
import com.nikipo.widgetoverlay.overlay.style.Limits;
import com.nikipo.widgetoverlay.overlay.style.NumberReading;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import java.util.function.ToIntFunction;

/**
 * A thin line with dots at equal distances, like a timeline. It is filled up to the value, see {@link ValueRange},
 * where a larger "marker" with a pale ring stands. It suits speed, height, climb rate and battery widgets.
 *
 * <p>The scale begins at the place of the part and has the "length" to the right, or upwards if it is "upright".
 * "width" is the thickness of the line, "dot" the size of the dots and "divisions" the number of spaces between them.
 */
final class DottedScalePart implements Part {

    private static final int MOST = 200;
    /** The pale ring around the marker, compared to it. */
    private static final double HALO = 1.8;
    private static final double HALO_OPACITY = 0.3;

    /** @param at from the line to the middle of the numbers below it, or to the right edge of those left of it */
    private record Numbers(Predicate<StyleInput> when, double at, Typeface typeface,
                           ToDoubleFunction<StyleInput> size, Function<StyleInput, Color> color) {

        static Numbers read(Fields fields) {
            return new Numbers(fields.condition("when"), fields.constant("at"), Typeface.read(fields),
                    fields.numberFrom(1, "size"), fields.color("color"));
        }
    }

    private final ValueRange range;
    private final Limits limits;
    private final boolean upright;
    private final ToDoubleFunction<StyleInput> length;
    private final ToDoubleFunction<StyleInput> width;
    private final ToIntFunction<StyleInput> divisions;
    private final ToDoubleFunction<StyleInput> dot;
    private final ToDoubleFunction<StyleInput> marker;
    private final Function<StyleInput, Color> color;
    private final Function<StyleInput, Color> track;
    private final Numbers numbers;

    DottedScalePart(Fields fields) {
        range = ValueRange.read(fields);
        limits = fields.limits();
        upright = fields.has("upright") && fields.flag("upright");
        length = fields.numberFrom(1, "length");
        width = fields.numberFrom(0, "width");
        divisions = fields.count("divisions", MOST);
        dot = fields.numberFrom(0, "dot");
        marker = fields.numberFrom(0, "marker");
        color = fields.color("color");
        track = fields.color("track");
        numbers = fields.has("numbers") ? fields.object("numbers", Numbers::read) : null;
    }

    @Override
    public void paint(Graphics2D g, StyleInput input) {
        Color fill = color.apply(input);
        Color empty = track.apply(input);
        paintLine(g, input, 0, 1, empty);
        if (range.start(input) != range.end(input)) {
            paintLine(g, input, range.start(input), range.end(input), fill);
        }
        // Solid at the usual opacity of the track, so the line does not shine through.
        Color ahead = Drawing.faded(Drawing.mix(Color.BLACK, new Color(empty.getRGB()), 0.6),
                Math.min(1, empty.getAlpha() / 64.0));
        int count = divisions.applyAsInt(input);
        for (int i = 0; i <= count; i++) {
            double fraction = (double) i / count;
            boolean reached = range.known(input) && fraction >= range.low(input) && fraction <= range.high(input);
            paintDot(g, input, fraction, dot.applyAsDouble(input), reached ? fill : ahead);
            if (numbers != null && numbers.when.test(input)) {
                paintNumber(g, input, fraction);
            }
        }
        if (range.known(input)) {
            double size = marker.applyAsDouble(input);
            paintDot(g, input, range.end(input), size * HALO, Drawing.faded(fill, HALO_OPACITY));
            paintDot(g, input, range.end(input), size, fill);
        }
    }

    private double x(StyleInput input, double fraction) {
        return upright ? 0 : length.applyAsDouble(input) * fraction;
    }

    private double y(StyleInput input, double fraction) {
        return upright ? -length.applyAsDouble(input) * fraction : 0;
    }

    private void paintLine(Graphics2D g, StyleInput input, double from, double to, Color ink) {
        Drawing.line(g, new Line2D.Double(x(input, from), y(input, from), x(input, to), y(input, to)), ink,
                width.applyAsDouble(input));
    }

    private void paintDot(Graphics2D g, StyleInput input, double fraction, double size, Color ink) {
        g.setColor(ink);
        g.fill(new Ellipse2D.Double(x(input, fraction) - size / 2, y(input, fraction) - size / 2, size, size));
    }

    private void paintNumber(Graphics2D g, StyleInput input, double fraction) {
        double value = limits.valueAt(input, fraction);
        // One decimal is enough beside a dot.
        String text = NumberReading.format(value, Math.abs(value - Math.rint(value)) < 0.01 ? 0 : 1);
        Lettering lettering = numbers.typeface.of(input, numbers.size.applyAsDouble(input));
        Color ink = numbers.color.apply(input);
        if (upright) {
            lettering.draw(g, text, -numbers.at - lettering.width(text),
                    y(input, fraction) + lettering.capitalHeight() / 2, ink);
        } else {
            lettering.drawCentered(g, text, x(input, fraction), numbers.at, ink);
        }
    }
}
