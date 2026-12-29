package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.widget.StyleInput;
import com.nikipo.widgetoverlay.overlay.widget.WidgetStyle.Size;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;

/**
 * A plate with a tip that points down at the value on a level bar below it. The plate stops at the ends of the bar,
 * but the tip is always at the value. It suits scales that carry their number along.
 *
 * <p>Fields: "content", the part on the plate, usually the value; "paddingX" and "paddingY" around it; "tip", the
 * height of the tip and half its width; "color"; "withoutValue", the colour while there is no value, when the plate
 * stands at the start and has no tip; and those of {@link ValueRange}. It is as wide as the room around it.
 */
final class CalloutPart implements Part {

    private final ValueRange range;
    private final Part content;
    private final ToDoubleFunction<StyleInput> paddingX;
    private final ToDoubleFunction<StyleInput> paddingY;
    private final ToDoubleFunction<StyleInput> tip;
    private final Function<StyleInput, Color> color;
    private final Function<StyleInput, Color> withoutValue;

    CalloutPart(Fields fields) {
        range = ValueRange.read(fields);
        content = fields.object("content", Parts::read);
        paddingX = fields.number("paddingX");
        paddingY = fields.number("paddingY");
        tip = fields.numberFrom(0, "tip");
        color = fields.color("color");
        withoutValue = fields.color("withoutValue");
    }

    private Size plate(StyleInput input) {
        Size size = content.size(input);
        return new Size(size.width() + 2 * paddingX.applyAsDouble(input),
                size.height() + 2 * paddingY.applyAsDouble(input));
    }

    @Override
    public Size size(StyleInput input) {
        return size(input, UNLIMITED);
    }

    @Override
    public Size size(StyleInput input, Size room) {
        Size plate = plate(input);
        return new Size(Double.isFinite(room.width()) ? room.width() : plate.width(),
                plate.height() + tip.applyAsDouble(input));
    }

    @Override
    public void paint(Graphics2D g, StyleInput input) {
        paint(g, input, UNLIMITED);
    }

    @Override
    public void paint(Graphics2D g, StyleInput input, Size room) {
        Size plate = plate(input);
        double width = size(input, room).width();
        double x = width * range.end(input);
        double left = Math.max(0, Math.min(width - plate.width(), x - plate.width() / 2));
        // One shape, so that a see-through colour has no seam.
        Path2D shape = new Path2D.Double(new Rectangle2D.Double(left, 0, plate.width(), plate.height()));
        if (range.known(input)) {
            double size = tip.applyAsDouble(input);
            shape.moveTo(Math.max(left, x - size), plate.height());
            shape.lineTo(x, plate.height() + size);
            shape.lineTo(Math.min(left + plate.width(), x + size), plate.height());
            shape.closePath();
        }
        g.setColor((range.known(input) ? color : withoutValue).apply(input));
        g.fill(shape);
        g.translate(left + paddingX.applyAsDouble(input), paddingY.applyAsDouble(input));
        content.paint(g, input);
    }
}
