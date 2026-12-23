package com.nikipo.ardupilotoverlay.overlay.style.glass;

import com.nikipo.ardupilotoverlay.overlay.style.BaseStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Icon;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.LevelColors;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.StateColors;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ChoiceProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

/** What the styles drawn for the glass category have in common: glass panel, colours and font. */
abstract class GlassStyle extends BaseStyle {

    static final String ICE = "#8ad4ffff";
    static final String SOFT_WHITE = "#ffffffd9";

    static final ColorProperty ACCENT = Drawing.accent(ICE);
    static final ColorProperty LABEL_COLOR = Drawing.labelColor(SOFT_WHITE);
    static final ColorProperty TRACK = Drawing.track("#ffffff47");

    static final LevelColors LEVELS = new LevelColors("#5fdca6ff", "#ffc65cff", "#ff8b7bff");
    static final StateColors STATES =
            new StateColors("#e6ecf3ff", ICE, "#5fdca6ff", "#ffc65cff", "#ff8b7bff");

    private final GlassSurface surface;
    private final ChoiceProperty font;

    GlassStyle(String id, String name, PanelLook look) {
        super(StyleCategory.GLASS, id, name, look);
        this.surface = new GlassSurface(id, look);
        this.font = new ChoiceProperty(key(id, "font"), "Font", "Inter", Lettering.NAMES, Section.TEXT);
    }

    /** The settings of the style itself. Font and glass are added to them. */
    abstract List<StyleProperty<?>> ownProperties();

    /** Like {@link #contentApplies}, for the style's own settings. */
    boolean ownApplies(StyleProperty<?> property, StyleInput input) {
        return true;
    }

    @Override
    protected final List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(ownProperties());
        all.add(font);
        all.addAll(GlassSurface.properties());
        return all;
    }

    @Override
    protected final boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return surface.applies(property, input) && ownApplies(property, input);
    }

    /** Keeps the ends of capsules round: Java2D squeezes corners that are larger than the panel. */
    @Override
    protected Shape panelShape(StyleInput input, double width, double height) {
        Shape shape = super.panelShape(input, width, height);
        if (shape instanceof RoundRectangle2D box) {
            double corner = Math.min(box.getArcWidth(), Math.min(box.getWidth(), box.getHeight()));
            box.setRoundRect(box.getX(), box.getY(), box.getWidth(), box.getHeight(), corner, corner);
        }
        return shape;
    }

    @Override
    protected void paintBackground(Graphics2D g, StyleInput input, Shape shape) {
        super.paintBackground(g, input, shape);
        surface.paint(g, input, shape);
    }

    Lettering lettering(StyleInput input, double size) {
        return Lettering.of(input.get(font), size);
    }

    /** The caption font, made smaller if the text would be wider than the room for it. */
    static Lettering label(String text, double size, double room) {
        return Lettering.label(size).fitting(text, room);
    }

    /** An icon in the middle of a tinted circle. */
    static void paintBubble(Graphics2D g, Icon icon, double x, double y, double size, Color color) {
        g.setColor(Drawing.faded(color, 0.22));
        g.fill(new Ellipse2D.Double(x, y, size, size));
        double iconSize = size * 0.56;
        icon.draw(g, x + (size - iconSize) / 2, y + (size - iconSize) / 2, iconSize, color);
    }
}
