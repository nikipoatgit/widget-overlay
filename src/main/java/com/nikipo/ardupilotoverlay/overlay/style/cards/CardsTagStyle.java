package com.nikipo.ardupilotoverlay.overlay.style.cards;

import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.StateColors;
import com.nikipo.ardupilotoverlay.overlay.style.StatusReading;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

/** A card with a state on a wide tag that is filled with the colour of the state. */
final class CardsTagStyle extends CardsTile {

    private static final String ID = "cardTag";
    private static final NumberProperty TAG_HEIGHT =
            new NumberProperty(key(ID, "tagHeight"), "Tag height", 62.0, 30, 200, 2, Section.DETAILS);
    private static final NumberProperty TAG_CORNERS =
            new NumberProperty(key(ID, "tagCorners"), "Tag corners", 12.0, 0, 60, 2, Section.DETAILS);

    private final StatusReading reading;
    private final StateColors colors;

    CardsTagStyle(Subject subject, CardsTheme theme) {
        super(ID, "Tag card", subject.status(), theme.withText("#ffffffff", theme.label()), WIDTH, HEIGHT, 40);
        reading = subject.status();
        colors = theme.states();
    }

    @Override
    List<StyleProperty<?>> cardProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(colors.properties());
        all.addAll(List.of(TAG_HEIGHT, TAG_CORNERS));
        return all;
    }

    @Override
    void paintText(Graphics2D g, StyleInput input, Rectangle2D area) {
        paintLabel(g, input, 0, 0, area.getWidth());
    }

    @Override
    void paintGraphic(Graphics2D g, StyleInput input, double width, double height) {
        double tag = Math.min(input.get(TAG_HEIGHT), height);
        double corner = 2 * input.get(TAG_CORNERS);
        g.setColor(colors.of(input, reading.level(input)));
        g.fill(new RoundRectangle2D.Double(0, height - tag, width, tag, corner, corner));
        String state = reading.text(input);
        Lettering.of(input.get(font), input.get(valueSize)).fitting(state, width - 28)
                .drawCentered(g, state, width / 2, height - tag / 2, input.color(text));
    }
}
