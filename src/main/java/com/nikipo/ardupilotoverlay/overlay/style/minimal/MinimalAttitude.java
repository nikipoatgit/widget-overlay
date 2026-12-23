package com.nikipo.ardupilotoverlay.overlay.style.minimal;

import com.nikipo.ardupilotoverlay.overlay.style.AttitudeReading;
import com.nikipo.ardupilotoverlay.overlay.style.AttitudeStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Line2D;

/** The parts that the minimal attitude styles share. */
final class MinimalAttitude {

    static final FlagProperty PITCH_LINES = new FlagProperty("minimalAttitude.pitchLines", "Pitch lines", false,
            Section.DETAILS);

    private static final double DOT = 7;

    private MinimalAttitude() {
    }

    static boolean applies(StyleProperty<?> property, StyleInput input) {
        return property != AttitudeStyle.PITCH_STEP && property != AttitudeStyle.PITCH_NUMBERS
                || input.get(PITCH_LINES);
    }

    /** Dots at 0, 30 and 60 degrees around the origin, and a pointer below them that always shows straight up. */
    static void paintRollDots(Graphics2D g, StyleInput input, double radius, Color color) {
        for (int angle = -60; angle <= 60; angle += 30) {
            double radians = Math.toRadians(angle);
            MinimalDrawing.dot(g, Math.sin(radians) * radius, -Math.cos(radians) * radius, DOT, color);
        }
        if (AttitudeReading.attitude(input) != null) {
            Graphics2D rotated = (Graphics2D) g.create();
            rotated.rotate(Math.toRadians(-AttitudeStyle.attitude(input).roll()));
            Drawing.pointer(rotated, 0, -radius + 9, 15, 0, input.color(MinimalDrawing.ACCENT));
            rotated.dispose();
        }
    }

    /** The fixed aircraft at the origin: a dot between two short wings. */
    static void paintMark(Graphics2D g, StyleInput input, double size) {
        Color color = input.color(MinimalDrawing.ACCENT);
        double width = input.get(AttitudeStyle.LINE_WIDTH) + 2;
        for (int side : new int[]{-1, 1}) {
            Drawing.line(g, new Line2D.Double(side * size * 0.24, 0, side * (size - width) / 2, 0), color, width);
        }
        MinimalDrawing.dot(g, 0, 0, width * 2, color);
    }
}
