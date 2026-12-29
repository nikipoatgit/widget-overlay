package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.style.Drawing;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;
import com.nikipo.widgetoverlay.overlay.widget.WidgetStyle.Size;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;
import java.util.function.ToIntFunction;

/**
 * Bent arrows one behind the other that light up to the value, see {@link ValueRange}. They go up from the
 * lower edge of the part, or "down" from the upper one. Two of them with "towards" suit climb rates and everything else that has two directions.
 *
 * <p>"width" and "thickness" are those of one arrow, and "rise" is how much higher its tip is, compared to the width.
 * "start" is the distance to the first arrow and "space" the one between them. "upright" is the angle of the
 * {@link SlantedPart} around it, if there is one. Every arrow then stays upright, and only the row leans.
 */
final class ChevronsPart implements Part {

    private static final int MOST = 50;

    private final ValueRange range;
    private final ToIntFunction<StyleInput> count;
    private final ToDoubleFunction<StyleInput> width;
    private final ToDoubleFunction<StyleInput> thickness;
    private final double rise;
    private final double start;
    private final double space;
    private final int direction;
    private final ToDoubleFunction<StyleInput> upright;
    private final Function<StyleInput, Color> color;
    private final Function<StyleInput, Color> track;

    ChevronsPart(Fields fields) {
        range = ValueRange.read(fields);
        count = fields.count("count", MOST);
        width = fields.number("width");
        thickness = fields.number("thickness");
        rise = fields.constant("rise");
        start = fields.constant("start");
        space = fields.constant("space");
        direction = fields.has("down") && fields.flag("down") ? 1 : -1;
        upright = fields.numberOr("upright", 0);
        color = fields.color("color");
        track = fields.color("track");
    }

    @Override
    public Size size(StyleInput input) {
        double across = width.applyAsDouble(input);
        return new Size(across, start + count.applyAsInt(input) * (thickness.applyAsDouble(input) + space) - space
                + across * rise);
    }

    @Override
    public void paint(Graphics2D g, StyleInput input) {
        int arrows = count.applyAsInt(input);
        double half = width.applyAsDouble(input) / 2;
        double tip = 2 * half * rise;
        double thick = thickness.applyAsDouble(input);
        double shift = SlantedPart.factor(upright.applyAsDouble(input));
        g.translate(half, direction < 0 ? size(input).height() : 0);
        for (int i = 0; i < arrows; i++) {
            double y = direction * (start + i * (thick + space));
            Graphics2D own = (Graphics2D) g.create();
            own.translate(0, y);
            own.shear(shift, 0);
            own.scale(1, direction);
            Path2D chevron = new Path2D.Double();
            chevron.moveTo(-half, 0);
            chevron.lineTo(0, tip);
            chevron.lineTo(half, 0);
            chevron.lineTo(half, thick);
            chevron.lineTo(0, tip + thick);
            chevron.lineTo(-half, thick);
            chevron.closePath();
            own.setColor(Drawing.mix(track.apply(input), color.apply(input), range.part(input, i, arrows)));
            own.fill(chevron);
            own.dispose();
        }
    }
}
