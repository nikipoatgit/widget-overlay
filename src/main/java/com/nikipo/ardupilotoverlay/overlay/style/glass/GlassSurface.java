package com.nikipo.ardupilotoverlay.overlay.style.glass;

import com.nikipo.ardupilotoverlay.overlay.style.BaseStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Panel;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.RectangularShape;
import java.util.List;

/** What makes a panel look like smoked glass: a bright rim that fades downwards and a faint sheen at the top. */
final class GlassSurface {

    private static final String SMOKE = "#10151e99";

    private static final ColorProperty RIM =
            new ColorProperty("glass.rim", "Glass rim", "#ffffff80", Section.BORDER);
    private static final NumberProperty RIM_WIDTH =
            new NumberProperty("glass.rimWidth", "Glass rim width", 2.0, 0, 10, 1, Section.BORDER);
    private static final NumberProperty SHEEN =
            new NumberProperty("glass.sheen", "Sheen at the top (%)", 8.0, 0, 50, 2, Section.BACKGROUND);

    /** What is left of the rim at the bottom. */
    private static final double RIM_END = 0.2;
    private static final double SHEEN_HEIGHT = 90;

    /** The same setting as in {@link Panel}, which does not tell styles whether it is on. */
    private final FlagProperty shown;

    GlassSurface(String styleId, PanelLook look) {
        shown = new FlagProperty(BaseStyle.key(styleId, "panel"), "Show background", look.shown(), Section.BACKGROUND);
    }

    static PanelLook box(double corners, double padding) {
        return PanelLook.box(SMOKE, corners, padding);
    }

    static PanelLook disc(double padding) {
        return PanelLook.disc(SMOKE, padding);
    }

    static List<StyleProperty<?>> properties() {
        return List.of(SHEEN, RIM, RIM_WIDTH);
    }

    /** False for the glass settings while there is no glass. */
    boolean applies(StyleProperty<?> property, StyleInput input) {
        if (property == RIM) {
            return input.get(shown) && input.get(RIM_WIDTH) > 0;
        }
        return property != RIM_WIDTH && property != SHEEN || input.get(shown);
    }

    /** Draws sheen and rim over the filled panel. */
    void paint(Graphics2D g, StyleInput input, Shape panel) {
        // All panels are rectangles with round corners or ellipses.
        RectangularShape shape = (RectangularShape) panel;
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
