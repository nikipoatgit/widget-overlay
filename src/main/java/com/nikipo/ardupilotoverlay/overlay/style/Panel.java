package com.nikipo.ardupilotoverlay.overlay.style;

import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Color;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;

/** The background and border that every style offers, so these settings are the same everywhere. */
public final class Panel {

    private final boolean round;
    private final FlagProperty shown;
    private final ColorProperty color;
    private final NumberProperty corners;
    private final NumberProperty padding;
    private final NumberProperty borderWidth;
    private final ColorProperty borderColor;

    /** @param prefix makes the keys unique, because the background is what tells styles apart */
    Panel(String prefix, PanelLook look) {
        round = look.round();
        shown = new FlagProperty(prefix + "panel", "Show background", look.shown(), Section.BACKGROUND);
        color = new ColorProperty(prefix + "background", "Background", look.color(), Section.BACKGROUND);
        corners = new NumberProperty(prefix + "corners", "Rounded corners", look.corners(), 0, 100, 2,
                Section.BACKGROUND);
        padding = new NumberProperty(prefix + "padding", "Padding", look.padding(), 0, 100, 2, Section.BACKGROUND);
        borderWidth = new NumberProperty(prefix + "border", "Border width", look.borderWidth(), 0, 20, 1,
                Section.BORDER);
        borderColor = new ColorProperty(prefix + "borderColor", "Border", look.borderColor(), Section.BORDER);
    }

    List<StyleProperty<?>> properties() {
        return round ? List.of(shown, color, padding, borderWidth, borderColor)
                : List.of(shown, color, corners, padding, borderWidth, borderColor);
    }

    /** Whether the setting changes anything, as far as the panel knows. */
    boolean applies(StyleProperty<?> property, StyleInput input) {
        if (property == color || property == padding) {
            return input.get(shown);
        }
        if (property == corners) {
            return input.get(shown) || input.get(borderWidth) > 0;
        }
        return property != borderColor || input.get(borderWidth) > 0;
    }

    boolean shown(StyleInput input) {
        return input.get(shown);
    }

    Color color(StyleInput input) {
        return input.color(color);
    }

    double borderWidth(StyleInput input) {
        return input.get(borderWidth);
    }

    Color borderColor(StyleInput input) {
        return input.color(borderColor);
    }

    /** Distance from the edge of the widget to its content. */
    double inset(StyleInput input) {
        return (input.get(shown) ? input.get(padding) : 0) + input.get(borderWidth);
    }

    /** The outline of the background, in the middle of the border. */
    Shape shape(StyleInput input, double width, double height) {
        double edge = input.get(borderWidth) / 2;
        double corner = Math.min(2 * input.get(corners), Math.min(width, height) - 2 * edge);
        return round ? new Ellipse2D.Double(edge, edge, width - 2 * edge, height - 2 * edge)
                : new RoundRectangle2D.Double(edge, edge, width - 2 * edge, height - 2 * edge, corner, corner);
    }
}
