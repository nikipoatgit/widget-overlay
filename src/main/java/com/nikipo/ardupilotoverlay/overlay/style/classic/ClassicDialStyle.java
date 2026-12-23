package com.nikipo.ardupilotoverlay.overlay.style.classic;

import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;

import java.awt.Graphics2D;

/** A round matte dial: scale around the top, needle in the middle and the number in a window below. */
final class ClassicDialStyle extends ClassicScaleStyle {

    private static final String ID = "classicDial";
    private static final double RADIUS = 112;
    private static final double START = -116;
    private static final double SWEEP = 232;

    ClassicDialStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Full dial", subject, ClassicInk.DARK, rangesFor(subject), 38,
                PanelLook.disc(ClassicInk.FACE, 8));
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(2 * RADIUS, 2 * RADIUS);
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        g.translate(RADIUS, RADIUS);
        scale.paint(g, input, RADIUS, START, SWEEP);
        paintValue(g, input, 0, 58, 0, 110);
        paintLabel(g, input, 0, 91, 0, 112);
        paintNeedle(g, input, START, SWEEP, RADIUS - 20);
    }
}
