package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.style.Drawing;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;
import com.nikipo.widgetoverlay.overlay.widget.WidgetStyle.Size;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.geom.Rectangle2D;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

/**
 * Fills the background of the widget up to the value, like a glass, also behind the padding. It suits all widgets
 * with a scale and with content that stays readable on the colour. It takes no room and draws nothing without a value.
 *
 * <p>Fields: "color"; "upwards", a condition, instead of to the right; "softEnd", half the length on which the end
 * fades out, because a hard edge behind text looks like a mistake; "edge" and "edgeColor" for a line at the end.
 */
final class PanelFillPart implements Part {

    private final ValueRange range;
    private final Predicate<StyleInput> upwards;
    private final Function<StyleInput, Color> color;
    private final double softEnd;
    private final ToDoubleFunction<StyleInput> edge;
    private final Function<StyleInput, Color> edgeColor;

    PanelFillPart(Fields fields) {
        range = ValueRange.read(fields);
        upwards = fields.has("upwards") ? fields.condition("upwards") : input -> false;
        color = fields.color("color");
        softEnd = fields.has("softEnd") ? fields.constant("softEnd") : 0;
        edge = fields.numberOr("edge", 0);
        edgeColor = fields.has("edgeColor") ? fields.color("edgeColor") : color;
    }

    @Override
    public void paint(Graphics2D g, StyleInput input) {
        double level = range.end(input);
        if (!range.known(input) || level == 0) {
            return;
        }
        boolean up = upwards.test(input);
        Size size = PanelEdge.size(g);
        double length = up ? size.height() : size.width();
        g.setPaint(paint(color.apply(input), up, length, level));
        PanelEdge.fillFromCorner(g, piece(size, up, 0, 1));
        double line = edge.applyAsDouble(input);
        if (line > 0 && level < 1) {
            g.setColor(edgeColor.apply(input));
            PanelEdge.fillFromCorner(g, piece(size, up, Math.max(0, level - line / length), level));
        }
    }

    private Paint paint(Color full, boolean up, double length, double level) {
        if (level >= 1) {
            return full;
        }
        Color clear = Drawing.faded(full, 0);
        float end = (float) (length * (up ? 1 - level : level));
        // The two points of a gradient must not be the same.
        float soft = (float) Math.max(0.01, softEnd);
        return up ? new GradientPaint(0, end + soft, full, 0, end - soft, clear)
                : new GradientPaint(end - soft, 0, full, end + soft, 0, clear);
    }

    private static Rectangle2D piece(Size size, boolean up, double from, double to) {
        return up ? new Rectangle2D.Double(0, size.height() * (1 - to), size.width(), size.height() * (to - from))
                : new Rectangle2D.Double(size.width() * from, 0, size.width() * (to - from), size.height());
    }
}
