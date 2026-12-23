package com.nikipo.ardupilotoverlay.overlay.style.classic;

import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Arc2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;

/** The upper part of a large compass card, wide and low for the top of the picture. */
final class ClassicSegmentStyle extends ClassicCompassStyle {

    private static final String ID = "classicSegment";
    private static final ColorProperty MARK =
            new ColorProperty(key(ID, "mark"), "Mark", ClassicInk.ORANGE, Section.COLORS);
    private static final NumberProperty VISIBLE =
            new NumberProperty(key(ID, "visible"), "Visible directions (°)", 120.0, 60, 240, 10, Section.SCALE);

    private static final double RADIUS = 330;
    /** Angle of the end of the drawn part. */
    private static final double END = 40;
    private static final double WIDTH = 440;
    private static final double HEIGHT = 128;
    private static final double TOP = 12;

    ClassicSegmentStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Card segment", subject, new ClassicRose(ID, "Degrees"), 44, true,
                PanelLook.box(ClassicInk.FACE, 22, 10));
    }

    @Override
    List<StyleProperty<?>> ownProperties() {
        return List.of(MARK, VISIBLE);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(WIDTH, HEIGHT);
    }

    @Override
    protected Shape panelShape(StyleInput input, double width, double height) {
        double radius = RADIUS + TOP + (height - HEIGHT) / 2;
        double corner = ((RoundRectangle2D) super.panelShape(input, width, height)).getArcWidth() / 2;
        // Where the arc would meet the sides.
        double side = radius - Math.sqrt(radius * radius - width * width / 4);
        double bend = Math.min(corner, (height - side) / 2);
        double end = Math.toDegrees(Math.asin((width / 2 - bend) / radius));
        Path2D shape = new Path2D.Double(new Arc2D.Double(width / 2 - radius, 0, 2 * radius, 2 * radius,
                90 + end, -2 * end, Arc2D.OPEN));
        shape.quadTo(width, side, width, side + bend);
        shape.lineTo(width, height - bend);
        shape.quadTo(width, height, width - bend, height);
        shape.lineTo(bend, height);
        shape.quadTo(0, height, 0, height - bend);
        shape.lineTo(0, side + bend);
        shape.quadTo(0, side, bend, radius - Math.sqrt(radius * radius - Math.pow(width / 2 - bend, 2)));
        shape.closePath();
        return shape;
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        g.translate(WIDTH / 2, RADIUS + TOP);
        rose.paintPart(g, input, RADIUS, reading.value(input), 2 * END / input.get(VISIBLE), END);
        Drawing.pointer(g, 0, -RADIUS + 3, 14, 180,
                hasValue(input) ? input.color(MARK) : Drawing.faded(input.color(MARK), 0.4));
        double bottom = HEIGHT - RADIUS - TOP;
        paintValue(g, input, 0, bottom - 46, 150);
        paintLabel(g, input, 0, bottom - 12, 200);
    }
}
