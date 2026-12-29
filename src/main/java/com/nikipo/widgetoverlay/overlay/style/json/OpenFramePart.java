package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.style.Drawing;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;
import com.nikipo.widgetoverlay.overlay.widget.WidgetStyle.Size;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.util.List;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;

/**
 * A frame that is not closed: brackets at both sides, or with "cornersOnly" just the four corners. It suits
 * values and states without a background, as "background" of a box or at a fixed place.
 *
 * <p>"arm" is how far the lines go around each corner. "opening" says it in another way: how many percent of the
 * upper and lower edge are open. "tip" is the side with a small tip that points outwards.
 */
final class OpenFramePart extends SizedPart {

    private static final List<String> SIDES = List.of("None", "Left", "Right");
    private static final double TIP_LENGTH = 10;
    private static final double TIP_HALF_HEIGHT = 9;

    private final ToDoubleFunction<StyleInput> arm;
    private final ToDoubleFunction<StyleInput> opening;
    private final boolean cornersOnly;
    private final Function<StyleInput, String> tip;
    private final ToDoubleFunction<StyleInput> line;
    private final Function<StyleInput, Color> color;

    OpenFramePart(Fields fields) {
        super(fields);
        opening = fields.has("opening") ? fields.number("opening") : null;
        arm = opening == null ? fields.number("arm") : null;
        cornersOnly = fields.has("cornersOnly") && fields.flag("cornersOnly");
        if (cornersOnly && arm == null) {
            throw fields.error("cornersOnly", "needs \"arm\"");
        }
        tip = fields.has("tip") ? fields.choice("tip", SIDES) : input -> "None";
        line = fields.numberFrom(0, "line");
        color = fields.color("color");
    }

    @Override
    void paintArea(Graphics2D g, StyleInput input, Size size) {
        double inward = opening == null ? arm.applyAsDouble(input)
                : size.width() / 2 * (1 - opening.applyAsDouble(input) / 100);
        for (int side : new int[]{-1, 1}) {
            double edge = side < 0 ? 0 : size.width();
            Path2D path = new Path2D.Double();
            path.moveTo(edge - side * inward, 0);
            path.lineTo(edge, 0);
            if (cornersOnly) {
                path.lineTo(edge, inward);
                paint(g, input, path);
                path = new Path2D.Double();
                path.moveTo(edge, size.height() - inward);
            } else if (tip.apply(input).equals(SIDES.get(side < 0 ? 1 : 2))) {
                path.lineTo(edge, size.height() / 2 - TIP_HALF_HEIGHT);
                path.lineTo(edge + side * TIP_LENGTH, size.height() / 2);
                path.lineTo(edge, size.height() / 2 + TIP_HALF_HEIGHT);
            }
            path.lineTo(edge, size.height());
            path.lineTo(edge - side * inward, size.height());
            paint(g, input, path);
        }
    }

    private void paint(Graphics2D g, StyleInput input, Path2D path) {
        Drawing.line(g, path, color.apply(input), line.applyAsDouble(input));
    }
}
