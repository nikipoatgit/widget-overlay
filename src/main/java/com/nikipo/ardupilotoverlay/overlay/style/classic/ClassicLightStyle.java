package com.nikipo.ardupilotoverlay.overlay.style.classic;

import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;

import java.awt.Graphics2D;

/** A light dial with dark print. The scale runs from the bottom round to the right, and the number fills the open quarter. */
final class ClassicLightStyle extends ClassicScaleStyle {

    private static final String ID = "classicLight";
    private static final double RADIUS = 112;
    private static final double START = -180;
    private static final double SWEEP = 270;

    ClassicLightStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Light dial", subject, ClassicInk.light(ID), ranges(), 36,
                PanelLook.disc("#f3efe6f2", 8));
    }

    private static ClassicRanges ranges() {
        return ClassicRanges.high(
                new ColorProperty(key(ID, "normal"), "Normal range", "#3f9d72ff", Section.COLORS),
                new ColorProperty(key(ID, "caution"), "Caution range", "#e0a020ff", Section.COLORS),
                new ColorProperty(key(ID, "limit"), "Limit range", "#d9573fff", Section.COLORS));
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(2 * RADIUS, 2 * RADIUS);
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        g.translate(RADIUS, RADIUS);
        scale.paint(g, input, RADIUS, START, SWEEP);
        paintValue(g, input, 100, 35, 1, 90);
        paintWrappedLabel(g, input, 52, 71, 60);
        paintNeedle(g, input, START, SWEEP, RADIUS - 20);
    }
}
