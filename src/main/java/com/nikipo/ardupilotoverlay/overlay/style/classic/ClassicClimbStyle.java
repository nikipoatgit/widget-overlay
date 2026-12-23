package com.nikipo.ardupilotoverlay.overlay.style.classic;

import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;

import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

/** A vertical speed dial: zero at the left, climbing turns the needle up and sinking turns it down. */
final class ClassicClimbStyle extends ClassicScaleStyle {

    private static final String ID = "classicClimb";
    private static final FlagProperty MARKS =
            new FlagProperty(key(ID, "marks"), "Up and down marks", true, Section.DETAILS);
    private static final double RADIUS = 112;
    private static final double START = 120;
    private static final double SWEEP = 300;

    ClassicClimbStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Climb dial", subject, ClassicInk.DARK, null, 36, PanelLook.disc(ClassicInk.FACE, 8));
    }

    @Override
    List<StyleProperty<?>> dialProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(super.dialProperties());
        all.add(MARKS);
        return all;
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(2 * RADIUS, 2 * RADIUS);
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        g.translate(RADIUS, RADIUS);
        scale.paint(g, input, RADIUS, START, SWEEP);
        if (input.get(MARKS)) {
            Drawing.pointer(g, -50, -30, 13, 0, input.color(ink.label()));
            Drawing.pointer(g, -50, 30, 13, 180, input.color(ink.label()));
        }
        paintUnit(g, input, 34, -34, 44);
        paintWrappedLabel(g, input, 38, 38, 42);
        paintValue(g, input, 104, 0, 1, 80);
        paintNeedle(g, input, START, SWEEP, RADIUS - 8);
    }
}
