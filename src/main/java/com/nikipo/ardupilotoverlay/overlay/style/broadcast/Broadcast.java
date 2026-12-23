package com.nikipo.ardupilotoverlay.overlay.style.broadcast;

import com.nikipo.ardupilotoverlay.overlay.style.BaseStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ChoiceProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;

/** What the flat sports graphics have in common: colours, type and solid blocks. */
final class Broadcast {

    static final StyleCategory CATEGORY = StyleCategory.BROADCAST;

    /** The one strong colour of the family, meant for solid blocks. */
    static final String BLUE = "#1f5bffff";
    /** The same hue, light enough for lines on a dark panel. */
    static final String LIGHT_BLUE = "#7ba7ffff";
    static final String INK = "#0e131be0";
    static final String GREY_TEXT = "#d3dae5ff";

    static final PanelLook PANEL = PanelLook.box(INK, 0, 0);

    private Broadcast() {
    }

    static ChoiceProperty font(String styleId) {
        return new ChoiceProperty(BaseStyle.key(styleId, "font"), "Font", "Saira", Lettering.NAMES, Section.TEXT);
    }

    static NumberProperty labelSize(String styleId, double size) {
        return new NumberProperty(BaseStyle.key(styleId, "labelSize"), "Label size", size, 14, 80, 1, Section.TEXT);
    }

    static NumberProperty valueSize(String styleId, double size) {
        return new NumberProperty(BaseStyle.key(styleId, "valueSize"), "Value size", size, 16, 200, 2, Section.TEXT);
    }

    /** Capitals get a little more space between them. */
    static Lettering caption(String font, double size) {
        return Lettering.of(font, size).spaced(0.03);
    }

    /** Draws text in the vertical middle of a line. */
    static void text(Graphics2D g, Lettering font, String text, double x, double middle, Color color) {
        font.draw(g, text, x, middle + font.capitalHeight() / 2, color);
    }

    /** The height the user wants, or more if the text needs it. */
    static double height(double wanted, double textHeight) {
        return Math.max(wanted, textHeight + 16);
    }

    /** Fills a part of the content that touches the edge, and follows the user's rounded corners there. */
    static void block(Graphics2D g, BaseStyle style, StyleInput input, Rectangle2D block, Color color) {
        g.setColor(color);
        g.fill(style.insidePanel(input, block));
    }

    static void fill(Graphics2D g, double x, double y, double width, double height, Color color) {
        g.setColor(color);
        g.fill(new Rectangle2D.Double(x, y, width, height));
    }
}
