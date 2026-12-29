package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.widget.StyleInput;
import com.nikipo.widgetoverlay.overlay.widget.WidgetStyle.Size;

import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Arc2D;
import java.awt.geom.Path2D;
import java.util.function.ToDoubleFunction;

/**
 * The upper part of a ring, for compasses and scales of which only a section is visible. As the part "arcBand" it is
 * the room around that section, and "content" is drawn around the middle of the ring. As "panelArc" of a file it
 * is the shape of the background, "top" below the upper edge of the content.
 *
 * @param radius of the outer edge
 * @param angle  the whole visible angle in degrees
 * @param band   distance between both edges
 */
record ArcBand(ToDoubleFunction<StyleInput> radius, ToDoubleFunction<StyleInput> angle,
               ToDoubleFunction<StyleInput> band, double top) {

    static ArcBand read(Fields fields) {
        return new ArcBand(fields.numberFrom(1, "radius"), fields.numberFrom(1, "angle"), fields.numberFrom(0, "band"),
                fields.has("top") ? fields.constant("top") : 0);
    }

    static Part part(Fields fields) {
        ArcBand arc = read(fields);
        Part content = fields.object("content", Parts::read);
        return new Part() {
            @Override
            public Size size(StyleInput input) {
                return arc.size(input);
            }

            @Override
            public void paint(Graphics2D g, StyleInput input) {
                g.translate(arc.size(input).width() / 2, arc.radius.applyAsDouble(input));
                content.paint(g, input);
            }
        };
    }

    Size size(StyleInput input) {
        double half = Math.toRadians(angle.applyAsDouble(input) / 2);
        double outer = radius.applyAsDouble(input);
        return new Size(2 * outer * Math.sin(Math.min(half, Math.PI / 2)),
                outer - (outer - band.applyAsDouble(input)) * Math.cos(half));
    }

    /**
     * The outline of a background.
     *
     * @param usual the one it would have as a box, which tells how far the border reaches inwards
     */
    Shape outline(StyleInput input, Shape usual, double width) {
        double inset = (width - size(input).width()) / 2;
        double grow = inset - usual.getBounds2D().getX();
        double x = width / 2;
        double y = inset + top + radius.applyAsDouble(input);
        double outer = radius.applyAsDouble(input) + grow;
        double inner = Math.max(1, radius.applyAsDouble(input) - band.applyAsDouble(input) - grow);
        double whole = angle.applyAsDouble(input);
        Path2D ring = new Path2D.Double();
        ring.append(new Arc2D.Double(x - outer, y - outer, 2 * outer, 2 * outer, 90 + whole / 2, -whole,
                Arc2D.OPEN), false);
        ring.append(new Arc2D.Double(x - inner, y - inner, 2 * inner, 2 * inner, 90 - whole / 2, whole,
                Arc2D.OPEN), true);
        ring.closePath();
        return ring;
    }
}
