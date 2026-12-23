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

import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/** A glider's climb meter: a half dial open to the right, with a band that grows from zero up or down. */
final class ClassicVarioStyle extends ClassicScaleStyle {

    private static final String ID = "classicVario";
    private static final ColorProperty UP =
            new ColorProperty(key(ID, "up"), "Climbing", ClassicInk.GREEN, Section.COLORS);
    private static final ColorProperty DOWN =
            new ColorProperty(key(ID, "down"), "Sinking", ClassicInk.AMBER, Section.COLORS);
    private static final ColorProperty TRACK = Drawing.track("#f5f2eb40");
    private static final NumberProperty BAND =
            new NumberProperty(key(ID, "band"), "Band width", 9.0, 2, 20, 1, Section.DETAILS);

    private static final double RADIUS = 106;
    private static final double RIGHT = 98;
    private static final double START = 192;
    private static final double SWEEP = 156;

    ClassicVarioStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Glider climb meter", subject, ClassicInk.DARK, null, 38,
                PanelLook.box(ClassicInk.FACE, 20, 10));
    }

    @Override
    List<StyleProperty<?>> dialProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(super.dialProperties());
        all.addAll(List.of(UP, DOWN, TRACK, BAND));
        return all;
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(RADIUS + RIGHT, 2 * RADIUS);
    }

    @Override
    protected Shape panelShape(StyleInput input, double width, double height) {
        Area shape = new Area(new Ellipse2D.Double(0, 0, height, height));
        shape.add(new Area(new Rectangle2D.Double(height / 2, 0, width, height)));
        shape.intersect(new Area(super.panelShape(input, width, height)));
        return shape;
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        g.translate(RADIUS, RADIUS);
        double band = input.get(BAND);
        double middle = RADIUS - band / 2;
        Drawing.arc(g, middle, START, SWEEP, band, BasicStroke.CAP_BUTT, input.color(TRACK));
        if (hasValue(input)) {
            double zero = START + SWEEP * limits.fraction(input, 0);
            Drawing.arc(g, middle, zero, angle(input, START, SWEEP) - zero, band, BasicStroke.CAP_BUTT,
                    input.color(reading.value(input) < 0 ? DOWN : UP));
        }
        scale.paint(g, input, RADIUS - band - 4, START, SWEEP);
        paintWrappedLabel(g, input, RIGHT / 2 + 8, -56, RIGHT - 14);
        paintValue(g, input, RIGHT - 2, 0, 1, RIGHT - 20);
        paintUnit(g, input, RIGHT / 2 + 8, 40, RIGHT - 14);
        paintNeedle(g, input, START, SWEEP, RADIUS - band - 8);
    }
}
