package com.nikipo.ardupilotoverlay.overlay.style.classic;

import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ChoiceProperty;

import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.util.ArrayList;
import java.util.List;

/** A quarter dial for a corner of the picture. Only the tip of the needle shows, and the number sits at its centre. */
final class ClassicCornerStyle extends ClassicScaleStyle {

    private static final String ID = "classicCorner";
    private static final double RADIUS = 206;
    /** Room for numbers and ticks that reach over the straight edges. */
    private static final double EDGE = 10;
    private static final double TEXT_WIDTH = 122;

    private final ChoiceProperty side;

    ClassicCornerStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Corner dial", subject, ClassicInk.DARK, rangesFor(subject), 52,
                PanelLook.box(ClassicInk.FACE, 18, 10));
        side = new ChoiceProperty(key(ID, "side"), "Centre at", subject.right() ? "Right" : "Left",
                List.of("Left", "Right"), Section.LAYOUT);
    }

    @Override
    List<StyleProperty<?>> dialProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(super.dialProperties());
        all.add(side);
        return all;
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(RADIUS + EDGE, RADIUS + EDGE);
    }

    @Override
    protected Shape panelShape(StyleInput input, double width, double height) {
        double left = input.get(side).equals("Right") ? 0 : -width;
        Area quarter = new Area(new Ellipse2D.Double(left, 0, 2 * width, 2 * height));
        quarter.intersect(new Area(super.panelShape(input, width, height)));
        return quarter;
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        boolean right = input.get(side).equals("Right");
        g.translate(right ? RADIUS : EDGE, RADIUS);
        // More is higher on both sides.
        double start = right ? -90 : 90;
        double sweep = right ? 90 : -90;
        scale.paint(g, input, RADIUS, start, sweep);
        int edge = right ? 1 : -1;
        paintValue(g, input, 0, -48, edge, TEXT_WIDTH);
        paintLabel(g, input, 0, -7, edge, TEXT_WIDTH);
        paintNeedleTip(g, input, start, sweep, 140, RADIUS - 20);
    }
}
