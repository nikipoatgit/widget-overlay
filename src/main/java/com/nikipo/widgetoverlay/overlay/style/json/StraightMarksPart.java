package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.style.Limits;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;
import com.nikipo.widgetoverlay.overlay.widget.WidgetStyle.Size;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;
import java.util.function.ToIntFunction;

/**
 * Equal short lines across a straight scale that does not move, for bars and columns. They divide the scale into
 * equal parts, "divisions", or there is only one at zero with "atZero". "length" is that of the scale and "size"
 * that of each line, which is centred on the scale.
 */
final class StraightMarksPart implements Part {

    private static final int MOST = 200;

    private final boolean upright;
    private final ToDoubleFunction<StyleInput> length;
    private final ToIntFunction<StyleInput> divisions;
    /** Null for equal parts. */
    private final Limits zero;
    private final ToDoubleFunction<StyleInput> size;
    private final ToDoubleFunction<StyleInput> thickness;
    private final Function<StyleInput, Color> color;

    StraightMarksPart(Fields fields) {
        upright = fields.has("upright") && fields.flag("upright");
        length = fields.number("length");
        zero = fields.has("atZero") && fields.flag("atZero") ? fields.limits() : null;
        divisions = zero == null ? fields.count("divisions", MOST) : null;
        size = fields.number("size");
        thickness = fields.number("thickness");
        color = fields.color("color");
    }

    @Override
    public Size size(StyleInput input) {
        double along = length.applyAsDouble(input);
        return upright ? new Size(0, along) : new Size(along, 0);
    }

    @Override
    public void paint(Graphics2D g, StyleInput input) {
        g.setColor(color.apply(input));
        if (zero != null) {
            paintMark(g, input, zero.fraction(input, 0));
            return;
        }
        int parts = divisions.applyAsInt(input);
        for (int i = 0; i <= parts; i++) {
            paintMark(g, input, (double) i / parts);
        }
    }

    /** @param fraction of the scale, which begins at the left or at the bottom */
    private void paintMark(Graphics2D g, StyleInput input, double fraction) {
        double place = length.applyAsDouble(input) * (upright ? 1 - fraction : fraction);
        double across = size.applyAsDouble(input);
        double thick = thickness.applyAsDouble(input);
        g.fill(upright ? new Rectangle2D.Double(-across / 2, place - thick / 2, across, thick)
                : new Rectangle2D.Double(place - thick / 2, -across / 2, thick, across));
    }
}
