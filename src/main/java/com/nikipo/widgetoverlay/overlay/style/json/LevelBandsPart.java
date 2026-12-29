package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.style.Drawing;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;
import com.nikipo.widgetoverlay.overlay.widget.WidgetStyle.Size;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.util.function.BiFunction;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

/**
 * The ranges of the group "levelColors" as bands one after the other, from the left, or from the bottom if it is
 * "upright". "gap" keeps them apart, and "withoutValue" is their opacity while there is no value. Suits scales of
 * batteries and signals. For round scales use the ranges of "dialScale".
 */
final class LevelBandsPart extends SizedPart {

    /** Fine enough, because the limits are whole percentages. */
    private static final int STEPS = 100;

    private final boolean upright;
    private final ToDoubleFunction<StyleInput> gap;
    private final double withoutValue;
    private final Predicate<StyleInput> known;
    private final BiFunction<StyleInput, Double, Color> colors;

    LevelBandsPart(Fields fields) {
        super(fields);
        upright = fields.has("upright") && fields.flag("upright");
        gap = fields.numberOr("gap", 0);
        withoutValue = fields.has("withoutValue") ? fields.opacity("withoutValue") : 1;
        known = ValueTest.KNOWN.of(fields.subject());
        colors = fields.levelColors();
    }

    @Override
    void paintArea(Graphics2D g, StyleInput input, Size size) {
        double opacity = known.test(input) ? 1 : withoutValue;
        int start = 0;
        for (int i = 1; i <= STEPS; i++) {
            Color color = colors.apply(input, (double) start / STEPS);
            if (i == STEPS || !color.equals(colors.apply(input, (double) i / STEPS))) {
                g.setColor(Drawing.faded(color, opacity));
                g.fill(band(size, (double) start / STEPS, (double) i / STEPS, gap.applyAsDouble(input)));
                start = i;
            }
        }
    }

    private Rectangle2D band(Size size, double from, double to, double space) {
        double length = upright ? size.height() : size.width();
        double begin = from * length + (from > 0 ? space : 0);
        double extent = Math.max(0, to * length - begin);
        return upright ? new Rectangle2D.Double(0, length - begin - extent, size.width(), extent)
                : new Rectangle2D.Double(begin, 0, extent, size.height());
    }
}
