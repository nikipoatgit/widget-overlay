package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.style.Drawing;
import com.nikipo.widgetoverlay.overlay.widget.Section;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;
import com.nikipo.widgetoverlay.overlay.widget.StyleProperty;
import com.nikipo.widgetoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.widgetoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.RectangularShape;
import java.util.List;

/**
 * What the settings of the group "glass" do to a background: a bright rim that fades downwards and a faint sheen
 * at the top. It suits every widget with a dark, see-through background.
 */
final class Glass {

    private static final ColorProperty RIM =
            new ColorProperty("glass.rim", "Glass rim", "#ffffff80", Section.BORDER);
    private static final NumberProperty RIM_WIDTH =
            new NumberProperty("glass.rimWidth", "Glass rim width", 2.0, 0, 10, 1, Section.BORDER);
    private static final NumberProperty SHEEN =
            new NumberProperty("glass.sheen", "Sheen at the top (%)", 8.0, 0, 50, 2, Section.BACKGROUND);
    static final List<StyleProperty<?>> SETTINGS = List.of(SHEEN, RIM, RIM_WIDTH);
    /** What is left of the rim at the bottom. */
    private static final double RIM_END = 0.2;
    private static final double SHEEN_HEIGHT = 90;

    private Glass() {
    }

    /** False for the glass settings while there is no background, and for the colour of a rim without width. */
    static boolean applies(StyleProperty<?> property, StyleInput input, boolean panelShown) {
        return !SETTINGS.contains(property) || panelShown && (property != RIM || input.get(RIM_WIDTH) > 0);
    }

    /** Draws sheen and rim over the filled background. */
    static void paint(Graphics2D g, StyleInput input, Shape panel) {
        // Nearly all backgrounds are rectangles with round corners or ellipses. Others stay plain.
        if (!(panel instanceof RectangularShape shape)) {
            return;
        }
        double top = shape.getMinY();
        double bright = Math.min(SHEEN_HEIGHT, shape.getHeight() * 0.6);
        double sheen = input.get(SHEEN) / 100;
        g.setPaint(fade(Drawing.faded(Color.WHITE, sheen), top, Drawing.faded(Color.WHITE, 0), top + bright));
        g.fill(shape);
        double width = input.get(RIM_WIDTH);
        if (width > 0) {
            RectangularShape rim = (RectangularShape) shape.clone();
            rim.setFrame(shape.getX() + width / 2, top + width / 2,
                    shape.getWidth() - width, shape.getHeight() - width);
            Color color = input.color(RIM);
            g.setPaint(fade(color, top, Drawing.faded(color, RIM_END), shape.getMaxY()));
            g.setStroke(new BasicStroke((float) width));
            g.draw(rim);
        }
    }

    private static GradientPaint fade(Color from, double top, Color to, double bottom) {
        return new GradientPaint(0, (float) top, from, 0, (float) bottom, to);
    }
}
