package com.nikipo.ardupilotoverlay.overlay.style.classic;

import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;

import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;

/** A half dial with a long needle, like a panel meter, above a row with label and number. */
final class ClassicHalfStyle extends ClassicScaleStyle {

    private static final String ID = "classicHalf";
    private static final double RADIUS = 130;
    private static final double ROW = 40;
    private static final double HEIGHT = RADIUS + 58;

    ClassicHalfStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Half dial", subject, ClassicInk.DARK, rangesFor(subject), 38,
                PanelLook.box(ClassicInk.FACE, 20, 12));
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(2 * RADIUS, HEIGHT);
    }

    @Override
    protected Shape panelShape(StyleInput input, double width, double height) {
        double radius = width / 2;
        Area dome = new Area(new Ellipse2D.Double(0, 0, width, width));
        dome.add(new Area(new Rectangle2D.Double(0, radius, width, height)));
        dome.intersect(new Area(super.panelShape(input, width, height)));
        return dome;
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        g.translate(RADIUS, RADIUS);
        scale.paint(g, input, RADIUS, -90, 180);
        paintLabel(g, input, 6 - RADIUS, ROW, -1, RADIUS - 6);
        paintValue(g, input, RADIUS - 2, ROW, 1, RADIUS - 10);
        paintNeedle(g, input, -90, 180, RADIUS - 22);
    }
}
