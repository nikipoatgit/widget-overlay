package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.style.Drawing;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;

/**
 * How the line of an arc looks, for all gauges and compasses that are made of arcs.
 *
 * @param color    of the whole line
 * @param cap      {@link BasicStroke#CAP_ROUND} or {@link BasicStroke#CAP_BUTT}
 * @param shading  field "shading": how much darker the line is at its start, in percent
 * @param fadeEnds field "fadeEnds": over which part of each half the line disappears towards its ends, from 0 to 1
 */
record ArcLook(Function<StyleInput, Color> color, int cap, ToDoubleFunction<StyleInput> shading, double fadeEnds) {

    private static final double SHADING_STEP = 4;
    /** Shorter arcs are shaded less, because a strong change over a short way looks blotchy. */
    private static final double FULLY_SHADED = 120;
    private static final double DARKEST = 0.8;
    private static final int FADING_PARTS = 60;
    /** Larger arcs are drawn without a picture of their own, which would need too much memory. */
    private static final double LARGEST = 2500;

    static ArcLook read(Fields fields) {
        return new ArcLook(fields.color("color"),
                fields.has("round") && fields.flag("round") ? BasicStroke.CAP_ROUND : BasicStroke.CAP_BUTT,
                fields.has("shading") ? fields.numberFrom(0, "shading") : input -> 0,
                fields.has("fadeEnds") ? fields.opacity("fadeEnds") : 0);
    }

    void paint(Graphics2D g, StyleInput input, double radius, double start, double sweep, double width) {
        Color ink = color.apply(input);
        double dark = DARKEST * Math.min(100, shading.applyAsDouble(input)) / 100;
        if (fadeEnds > 0) {
            paintFading(g, radius, start, sweep, width, ink);
        } else if (dark > 0) {
            paintShaded(g, radius, start, sweep, width, ink, dark);
        } else {
            Drawing.arc(g, radius, start, sweep, width, cap, ink);
        }
    }

    private void paintShaded(Graphics2D g, double radius, double start, double sweep, double width, Color ink,
                             double dark) {
        double length = Math.min(360, Math.abs(sweep));
        int steps = Math.max(1, (int) Math.ceil(length / SHADING_STEP));
        double brightness = 1 - dark * Math.min(1, length / FULLY_SHADED);
        Color first = new Color((int) (ink.getRed() * brightness), (int) (ink.getGreen() * brightness),
                (int) (ink.getBlue() * brightness), ink.getAlpha());
        Consumer<Graphics2D> parts = line -> {
            for (int i = 0; i < steps; i++) {
                Drawing.arc(line, radius, start + sweep * i / steps, sweep / steps, width, cap,
                        steps == 1 ? ink : Drawing.mix(first, ink, (double) i / (steps - 1)));
            }
        };
        double edge = radius + width;
        if (ink.getAlpha() == 255 || edge > LARGEST) {
            parts.accept(g);
        } else {
            Drawing.joined(g, new Rectangle2D.Double(-edge, -edge, 2 * edge, 2 * edge), parts);
        }
    }

    private void paintFading(Graphics2D g, double radius, double start, double sweep, double width, Color ink) {
        for (int i = 0; i < FADING_PARTS; i++) {
            double fromEnd = 1 - Math.abs(2 * (i + 0.5) / FADING_PARTS - 1);
            Drawing.arc(g, radius, start + sweep * i / FADING_PARTS, sweep / FADING_PARTS, width,
                    BasicStroke.CAP_BUTT, Drawing.faded(ink, Math.min(1, fromEnd / fadeEnds)));
        }
    }
}
