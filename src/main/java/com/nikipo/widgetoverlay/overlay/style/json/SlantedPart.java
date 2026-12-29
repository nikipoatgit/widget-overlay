package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.widget.StyleInput;
import com.nikipo.widgetoverlay.overlay.widget.WidgetStyle.Size;

import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;
import java.util.function.ToDoubleFunction;

/**
 * Lets another part, the "content", lean to the right by an "angle" in degrees, like letters in italics. Its lower
 * left corner stays where it is. A negative angle leans to the left, which turns something inside another slanted
 * part upright again. It suits sporty plates, bars and numbers. "panelSlant" of the file leans the background.
 */
final class SlantedPart implements Part {

    private static final double LARGEST = 60;

    private final ToDoubleFunction<StyleInput> angle;
    private final Part content;

    SlantedPart(Fields fields) {
        angle = fields.number("angle");
        content = fields.object("content", Parts::read);
    }

    /** How far a point moves to the right for each unit of height. */
    static double factor(double degrees) {
        return Math.tan(Math.toRadians(Math.max(-LARGEST, Math.min(LARGEST, degrees))));
    }

    /** Turns the box of a background into a slanted one that takes the same room. */
    static Shape inSameRoom(Shape box, double degrees) {
        if (degrees == 0) {
            return box;
        }
        Rectangle2D bounds = box.getBounds2D();
        double shift = factor(degrees) * bounds.getHeight();
        AffineTransform slant = AffineTransform.getTranslateInstance(bounds.getX() + shift, bounds.getY());
        slant.shear(-factor(degrees), 0);
        slant.scale(Math.max(0, bounds.getWidth() - shift) / bounds.getWidth(), 1);
        slant.translate(-bounds.getX(), -bounds.getY());
        return slant.createTransformedShape(box);
    }

    @Override
    public Size size(StyleInput input) {
        Size size = content.size(input);
        return new Size(size.width() + Math.abs(factor(angle.applyAsDouble(input))) * size.height(), size.height());
    }

    @Override
    public void paint(Graphics2D g, StyleInput input) {
        double height = content.size(input).height();
        double factor = factor(angle.applyAsDouble(input));
        g.translate(Math.max(0, -factor * height), height);
        g.shear(-factor, 0);
        g.translate(0, -height);
        content.paint(g, input);
    }
}
