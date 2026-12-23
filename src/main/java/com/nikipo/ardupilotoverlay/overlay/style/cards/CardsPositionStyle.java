package com.nikipo.ardupilotoverlay.overlay.style.cards;

import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Icon;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.PositionReading;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ChoiceProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

/** A card with latitude and longitude, below each other or side by side. */
final class CardsPositionStyle extends CardsTile {

    private static final String STACKED = "Below each other";
    private static final String BESIDE = "Side by side";
    private static final double GAP = 28;

    private final PositionReading reading;
    private final ChoiceProperty order;
    private final FlagProperty showIcon;
    private final ColorProperty accent;

    CardsPositionStyle(String id, String name, Subject subject, CardsTheme theme, boolean beside) {
        super(id, name, subject.position(), theme, beside ? 440 : 250, beside ? 66 : HEIGHT,
                beside ? 36 : 30);
        reading = subject.position();
        order = new ChoiceProperty(key(id, "order"), "Arrangement", beside ? BESIDE : STACKED,
                List.of(STACKED, BESIDE), Section.LAYOUT);
        showIcon = new FlagProperty(key(id, "icon"), "Show icon", true, Section.CONTENT);
        accent = Drawing.accent(theme.accent());
    }

    @Override
    List<StyleProperty<?>> cardProperties() {
        return List.of(order, showIcon, accent);
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return property == accent ? input.get(showIcon) : super.contentApplies(property, input);
    }

    @Override
    void paintText(Graphics2D g, StyleInput input, Rectangle2D area) {
        paintLabel(g, input, 0, 0, area.getWidth() - (input.get(showIcon) ? 34 : 0));
    }

    @Override
    void paintGraphic(Graphics2D g, StyleInput input, double width, double height) {
        if (input.get(showIcon)) {
            Icon.LOCATION.draw(g, width - 24, 0, 24, input.color(accent));
        }
        String latitude = reading.latitude(input);
        String longitude = reading.longitude(input);
        boolean beside = input.get(order).equals(BESIDE);
        double room = beside ? (width - GAP) / 2 : width;
        String longer = latitude.length() > longitude.length() ? latitude : longitude;
        Lettering letters = Lettering.of(input.get(font), input.get(valueSize)).fitting(longer, room);
        Color color = input.color(text);
        if (beside) {
            // The latitude always comes first.
            Graphics2D row = Drawing.unflipped(g, 0, width);
            letters.draw(row, latitude, 0, height, color);
            letters.draw(row, longitude, (width + GAP) / 2, height, color);
            row.dispose();
        } else {
            letters.draw(g, latitude, 0, height - letters.capitalHeight() - 14, color);
            letters.draw(g, longitude, 0, height, color);
        }
    }
}
