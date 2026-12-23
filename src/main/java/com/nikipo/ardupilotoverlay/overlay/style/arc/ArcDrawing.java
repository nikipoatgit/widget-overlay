package com.nikipo.ardupilotoverlay.overlay.style.arc;

import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.util.function.Consumer;

/** Colours and drawing helpers that make the arc styles one family. */
final class ArcDrawing {

    static final ColorProperty ACCENT = Drawing.accent("#22d3eeff");
    static final ColorProperty TRACK = Drawing.track("#ffffff61");
    static final ColorProperty TEXT = Drawing.text("#ffffffff");
    static final ColorProperty LABEL = Drawing.labelColor("#fffffff0");
    static final ColorProperty TIP_COLOR = new ColorProperty("arc.tipColor", "Marker", "#ffffffff", Section.COLORS);
    static final FlagProperty TIP = new FlagProperty("arc.tip", "Marker at the value", true, Section.DETAILS);
    static final NumberProperty SHADING =
            new NumberProperty("arc.shading", "Darker towards the start (%)", 35.0, 0, 100, 5, Section.DETAILS);
    static final String FONT = "Outfit";
    static final double SCALE_TEXT = 18;

    private static final double SHADING_STEP = 4;
    /** Shorter fills are shaded less, because a strong change over a short way looks blotchy. */
    private static final double FULLY_SHADED = 120;

    private ArcDrawing() {
    }

    static void track(Graphics2D g, StyleInput input, double radius, double from, double sweep, double width) {
        Drawing.arc(g, radius, from, sweep, width, BasicStroke.CAP_ROUND, input.color(TRACK));
    }

    /**
     * The filled part of an arc between two fractions of it, brightest at the value.
     *
     * @param origin where the fill starts, which is not the start of the arc when the value can be negative
     */
    static void fill(Graphics2D g, StyleInput input, double radius, double from, double sweep, double width,
                     double origin, double fraction, Color color) {
        double start = from + sweep * origin;
        double length = sweep * (fraction - origin);
        int steps = input.get(SHADING) == 0 ? 1 : Math.max(1, (int) Math.ceil(Math.abs(length) / SHADING_STEP));
        double brightness = 1 - 0.8 * input.get(SHADING) / 100 * Math.min(1, Math.abs(length) / FULLY_SHADED);
        Color dark = new Color((int) (color.getRed() * brightness), (int) (color.getGreen() * brightness),
                (int) (color.getBlue() * brightness), color.getAlpha());
        double edge = radius + width;
        Consumer<Graphics2D> parts = line -> {
            for (int i = 0; i < steps; i++) {
                Drawing.arc(line, radius, start + length * i / steps, length / steps, width, BasicStroke.CAP_ROUND,
                        steps == 1 ? color : Drawing.mix(dark, color, (double) i / (steps - 1)));
            }
        };
        if (color.getAlpha() == 255) {
            parts.accept(g);
        } else {
            Drawing.joined(g, new Rectangle2D.Double(-edge, -edge, 2 * edge, 2 * edge), parts);
        }
    }

    /** Marks the end of a fill, unless the user turned that off. */
    static void tip(Graphics2D g, StyleInput input, double radius, double angle, double thickness) {
        if (input.get(TIP)) {
            dot(g, radius, angle, thickness * 0.6, input.color(TIP_COLOR));
        }
    }

    /** A dot on an arc. */
    static void dot(Graphics2D g, double radius, double angle, double size, Color color) {
        g.setColor(color);
        g.fill(new Ellipse2D.Double(x(radius, angle) - size / 2, y(radius, angle) - size / 2, size, size));
    }

    /** Ticks that point inwards from a radius, including both ends of the arc. */
    static void ticks(Graphics2D g, double radius, double from, double sweep, int divisions, Color color) {
        for (int i = 0; i <= divisions; i++) {
            Drawing.tick(g, from + sweep * i / divisions, radius, radius - 7, 2.5, color);
        }
    }

    static double x(double radius, double angle) {
        return radius * Math.sin(Math.toRadians(angle));
    }

    static double y(double radius, double angle) {
        return -radius * Math.cos(Math.toRadians(angle));
    }

    /** The font for a number of a scale, smaller if the number would be too wide. */
    static Lettering scaleFont(String number, double maxWidth) {
        return Lettering.of(FONT, SCALE_TEXT).fitting(number, maxWidth);
    }

    /** Divisions that give the usual distance between the numbers of a scale, but never a crowd. */
    static double divisions(Subject subject) {
        double divisions = Math.max(2, Math.rint((subject.max() - subject.min()) / subject.step()));
        return divisions > 6 ? Math.rint(divisions / 2) : divisions;
    }
}
