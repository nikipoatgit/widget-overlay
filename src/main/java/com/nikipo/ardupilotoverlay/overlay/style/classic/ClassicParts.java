package com.nikipo.ardupilotoverlay.overlay.style.classic;

import com.nikipo.ardupilotoverlay.overlay.style.BaseStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ChoiceProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

/** Text, needles, number windows and settings that the dials share. */
final class ClassicParts {

    static final ChoiceProperty FONT =
            new ChoiceProperty("classic.font", "Font", "Condensed", Lettering.NAMES, Section.TEXT);
    static final FlagProperty SHOW_LABEL = BaseStyle.SHOW_LABEL;
    static final NumberProperty LABEL_SIZE =
            new NumberProperty("classic.labelSize", "Label size", 20.0, 10, 40, 1, Section.TEXT);

    private static final double LABEL_TRACKING = 0.05;
    private static final double WINDOW_CORNERS = 12;

    private ClassicParts() {
    }

    /** The user's font at a size, or smaller if the text would be wider than allowed. */
    static Lettering fitted(StyleInput input, double size, String text, double maxWidth) {
        return Lettering.of(input.get(FONT), size).fitting(text, maxWidth);
    }

    /** Small text in one line around a point. */
    static void caption(Graphics2D g, StyleInput input, String text, double x, double y, double maxWidth,
                        Color color) {
        captionFont(input, text, maxWidth).drawCentered(g, text, x, y, color);
    }

    static Lettering captionFont(StyleInput input, String text, double maxWidth) {
        return Lettering.of(input.get(FONT), input.get(LABEL_SIZE)).spaced(LABEL_TRACKING).fitting(text, maxWidth);
    }

    /** Like {@link #caption}, but breaks a long text into two lines before it gets smaller. */
    static void wrappedCaption(Graphics2D g, StyleInput input, String text, double x, double y, double maxWidth,
                               Color color) {
        int space = text.indexOf(' ');
        double size = input.get(LABEL_SIZE);
        if (space < 0 || Lettering.of(input.get(FONT), size).spaced(LABEL_TRACKING).width(text) <= maxWidth) {
            caption(g, input, text, x, y, maxWidth, color);
            return;
        }
        caption(g, input, text.substring(0, space), x, y - size * 0.5, maxWidth, color);
        caption(g, input, text.substring(space + 1), x, y + size * 0.5, maxWidth, color);
    }

    static void window(Graphics2D g, double x, double y, double width, double height, Color color) {
        g.setColor(color);
        g.fill(new RoundRectangle2D.Double(x - width / 2, y - height / 2, width, height,
                WINDOW_CORNERS, WINDOW_CORNERS));
    }

    /** A tapered needle on the origin, from one distance to another. A negative start gives it a tail. */
    static void needle(Graphics2D g, double angle, double from, double to, double width, Color color) {
        Path2D shape = new Path2D.Double();
        shape.moveTo(-width / 2, -from);
        shape.lineTo(-width * 0.16, -to);
        shape.lineTo(width * 0.16, -to);
        shape.lineTo(width / 2, -from);
        shape.closePath();
        g.setColor(color);
        g.fill(AffineTransform.getRotateInstance(Math.toRadians(angle)).createTransformedShape(shape));
    }

    static void hub(Graphics2D g, double radius, Color color) {
        g.setColor(color);
        g.fill(new Ellipse2D.Double(-radius, -radius, 2 * radius, 2 * radius));
    }

    /** The part of a circle around the origin below a level line. */
    static Shape circleBelow(double radius, double y) {
        double angle = Math.toDegrees(Math.asin(Math.max(-1, Math.min(1, -y / radius))));
        return new Arc2D.Double(-radius, -radius, 2 * radius, 2 * radius, 180 - angle, 180 + 2 * angle, Arc2D.CHORD);
    }
}
