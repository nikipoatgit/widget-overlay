package com.nikipo.ardupilotoverlay.overlay.style.cards;

import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Icon;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

/** The plainest card: a label and a large value. */
final class CardsValueStyle extends CardsTile {

    private static final String ID = "cardValue";

    private final Icon icon;
    private final FlagProperty showIcon;
    private final ColorProperty iconColor;
    private final NumberProperty iconSize;

    CardsValueStyle(Subject subject, CardsTheme theme) {
        super(ID, "Value card", subject.reading(), theme, WIDTH, HEIGHT, 68);
        icon = subject.icon();
        showIcon = new FlagProperty(key(ID, "icon"), "Show icon", true, Section.CONTENT);
        iconColor = Drawing.accent(theme.accent());
        iconSize = new NumberProperty(key(ID, "iconSize"), "Icon size", 26.0, 12, 80, 2, Section.DETAILS);
    }

    @Override
    List<StyleProperty<?>> cardProperties() {
        return List.of(showIcon, iconColor, iconSize);
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return property == iconColor || property == iconSize
                ? input.get(showIcon) : super.contentApplies(property, input);
    }

    @Override
    void paintText(Graphics2D g, StyleInput input, Rectangle2D area) {
        double labelRoom = area.getWidth() - (input.get(showIcon) ? input.get(iconSize) + 10 : 0);
        double labelHeight = paintLabel(g, input, 0, 0, labelRoom);
        double header = Math.max(labelHeight, input.get(showIcon) ? input.get(iconSize) : 0);
        paintValue(g, input, 0, area.getMaxY(), area.getWidth(), area.getHeight() - header, false);
    }

    @Override
    void paintGraphic(Graphics2D g, StyleInput input, double width, double height) {
        if (input.get(showIcon)) {
            double size = input.get(iconSize);
            // Level with the middle of the label.
            double y = Math.max(0, small(input).capitalHeight() / 2 - size / 2);
            icon.draw(g, width - size, y, size, input.color(iconColor));
        }
    }
}
