package com.nikipo.ardupilotoverlay.overlay.style.minimal;

import com.nikipo.ardupilotoverlay.overlay.style.AttitudeStyle;
import com.nikipo.ardupilotoverlay.overlay.style.BaseStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ChoiceProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.Paint;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.util.List;

/** Colours and shapes that make the minimal styles one family. */
final class MinimalDrawing {

    static final String FONT = "Inter";
    static final ColorProperty ACCENT = Drawing.accent("#f2d3a2ff");
    static final ColorProperty TEXT = Drawing.text("#ffffffff");
    static final ColorProperty LABEL = Drawing.labelColor("#ffffffe6");
    static final ColorProperty TRACK = Drawing.track("#ffffff80");
    static final String WARNING = "#ffd84dff";
    static final String BAD = "#ff6b6bff";

    /** Part of a strip at each end that fades out. */
    private static final float FADE = 0.3f;

    private MinimalDrawing() {
    }

    /** The side of the video the widget lines up with. */
    static ChoiceProperty align(String styleId, Subject subject) {
        return new ChoiceProperty(BaseStyle.key(styleId, "align"), "Align", subject.right() ? "Right" : "Left",
                List.of("Left", "Right"), Section.LAYOUT);
    }

    /** Of a row of marks, how many are lit. Anything above empty lights at least one. */
    static long lit(double fraction, int count) {
        return fraction > 0 ? Math.max(1, Math.round(fraction * count)) : 0;
    }

    static void dot(Graphics2D g, double x, double y, double size, Color color) {
        g.setColor(color);
        g.fill(new Ellipse2D.Double(x - size / 2, y - size / 2, size, size));
    }

    /** The opacity at a place on a strip whose ends fade out, from 0 to 1. */
    static double fade(double x, double width) {
        return Math.max(0, Math.min(1, Math.min(x, width - x) / (width * FADE)));
    }

    /** Colours a strip so that its ends fade out like {@link #fade}. */
    static Paint fadingPaint(Color color, double width) {
        Color clear = Drawing.faded(color, 0);
        return new LinearGradientPaint(0, 0, (float) width, 0, new float[]{0, FADE, 1 - FADE, 1},
                new Color[]{clear, color, color, clear});
    }

    /**
     * The part of the horizon inside an ellipse around the origin, or null if it is out of view.
     *
     * @param horizon see {@link AttitudeStyle#horizon}
     */
    static Line2D chord(AffineTransform horizon, double halfWidth, double halfHeight) {
        double x = horizon.getTranslateX() / halfWidth;
        double y = horizon.getTranslateY() / halfHeight;
        double dx = horizon.getScaleX() / halfWidth;
        double dy = horizon.getShearY() / halfHeight;
        double a = dx * dx + dy * dy;
        double b = x * dx + y * dy;
        double root = b * b - a * (x * x + y * y - 1);
        if (root <= 0) {
            return null;
        }
        // Distances along the horizon, from the point straight below or above the middle.
        double from = (-b - Math.sqrt(root)) / a;
        double to = (-b + Math.sqrt(root)) / a;
        return new Line2D.Double(-AttitudeStyle.balanced(-from, to), 0, AttitudeStyle.balanced(to, -from), 0);
    }
}
