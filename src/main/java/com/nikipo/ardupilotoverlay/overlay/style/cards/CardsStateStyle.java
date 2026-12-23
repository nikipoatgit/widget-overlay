package com.nikipo.ardupilotoverlay.overlay.style.cards;

import com.nikipo.ardupilotoverlay.overlay.style.Icon;
import com.nikipo.ardupilotoverlay.overlay.style.StateColors;
import com.nikipo.ardupilotoverlay.overlay.style.StatusReading;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/** A card with a state in words and its icon on a disc in the colour of the state. */
final class CardsStateStyle extends CardsTile {

    private static final String ID = "cardState";
    private static final NumberProperty BADGE_SIZE =
            new NumberProperty(key(ID, "badgeSize"), "Badge size", 44.0, 16, 100, 2, Section.DETAILS);
    private static final ColorProperty ICON_COLOR =
            new ColorProperty(key(ID, "iconColor"), "Icon", "#18222eff", Section.COLORS);

    private final StatusReading reading;
    private final Icon icon;
    private final StateColors colors;

    CardsStateStyle(Subject subject, CardsTheme theme) {
        super(ID, "State card", subject.status(), theme, WIDTH, HEIGHT, 50);
        reading = subject.status();
        icon = subject.icon();
        colors = theme.states();
    }

    @Override
    List<StyleProperty<?>> cardProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(colors.properties());
        all.addAll(List.of(ICON_COLOR, BADGE_SIZE));
        return all;
    }

    @Override
    void paintText(Graphics2D g, StyleInput input, Rectangle2D area) {
        double badge = input.get(BADGE_SIZE);
        double labelHeight = paintLabel(g, input, 0, 0, Math.max(40, area.getWidth() - badge - 10));
        paintValue(g, input, 0, area.getMaxY(), area.getWidth(),
                area.getHeight() - Math.max(labelHeight, badge + 6), false);
    }

    @Override
    void paintGraphic(Graphics2D g, StyleInput input, double width, double height) {
        double badge = input.get(BADGE_SIZE);
        g.setColor(colors.of(input, reading.level(input)));
        g.fill(new Ellipse2D.Double(width - badge, 0, badge, badge));
        double size = badge * 0.56;
        icon.draw(g, width - (badge + size) / 2, (badge - size) / 2, size, input.color(ICON_COLOR));
    }
}
