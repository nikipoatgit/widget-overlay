package com.nikipo.ardupilotoverlay.overlay.style.racing;

import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;

/** The slant that all shapes and texts of the racing styles share. */
final class RacingSlant {

    static final NumberProperty ANGLE =
            new NumberProperty("racing.slant", "Slant (°)", 11.0, 0, 25, 1, Section.LAYOUT);

    private RacingSlant() {
    }

    /** How far a point moves to the right for each unit of height. */
    static double factor(StyleInput input) {
        return Math.tan(Math.toRadians(input.get(ANGLE)));
    }

    /** Graphics in which everything leans to the right. The line through the point stays where it is. */
    static Graphics2D slanted(Graphics2D g, StyleInput input, double x, double y) {
        Graphics2D copy = (Graphics2D) g.create();
        copy.translate(x, y);
        copy.shear(-factor(input), 0);
        return copy;
    }

    /** The opposite: for circles and other parts that stay upright inside slanted graphics. */
    static Graphics2D upright(Graphics2D g, StyleInput input, double x, double y) {
        Graphics2D copy = (Graphics2D) g.create();
        copy.translate(x, y);
        copy.shear(factor(input), 0);
        return copy;
    }

    /** Turns the box of a panel into a slanted one that takes the same room. */
    static Shape panel(StyleInput input, Shape box) {
        Rectangle2D bounds = box.getBounds2D();
        double shift = factor(input) * bounds.getHeight();
        AffineTransform slant = AffineTransform.getTranslateInstance(bounds.getX() + shift, bounds.getY());
        slant.shear(-factor(input), 0);
        slant.scale(Math.max(0, bounds.getWidth() - shift) / bounds.getWidth(), 1);
        slant.translate(-bounds.getX(), -bounds.getY());
        return slant.createTransformedShape(box);
    }
}
