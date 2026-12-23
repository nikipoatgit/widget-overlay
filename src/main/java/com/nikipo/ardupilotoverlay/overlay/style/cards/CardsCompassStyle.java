package com.nikipo.ardupilotoverlay.overlay.style.cards;

import com.nikipo.ardupilotoverlay.overlay.style.Compass;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.NumberReading;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

/** A card with a small compass dial. For a heading the dial turns; for wind an arrow shows where it comes from. */
final class CardsCompassStyle extends CardsTile {

    private static final String ID = "cardCompass";
    private static final NumberProperty DIAL_SIZE =
            new NumberProperty(key(ID, "dialSize"), "Dial size", 96.0, 50, 300, 2, Section.DETAILS);
    private static final NumberProperty RING_WIDTH =
            new NumberProperty(key(ID, "ringWidth"), "Ring width", 8.0, 2, 24, 1, Section.DETAILS);
    private static final FlagProperty NAME =
            new FlagProperty(key(ID, "name"), "Direction name", true, Section.CONTENT);
    private static final FlagProperty MARKS =
            new FlagProperty(key(ID, "marks"), "Direction marks", true, Section.DETAILS);
    private static final double GAP = 16;

    private final NumberReading reading;
    private final boolean wind;
    private final ColorProperty accent;
    private final ColorProperty track;

    CardsCompassStyle(Subject subject, CardsTheme theme) {
        super(ID, "Compass card", subject.number(), theme, 240, HEIGHT, 56);
        reading = subject.number();
        wind = subject.kind() == Subject.Kind.WIND_DIRECTION;
        accent = Drawing.accent(theme.accent());
        track = Drawing.track(theme.track());
    }

    @Override
    List<StyleProperty<?>> cardProperties() {
        return List.of(accent, track, NAME, MARKS, DIAL_SIZE, RING_WIDTH);
    }

    @Override
    List<String> fittingTexts(StyleInput input) {
        return List.of(NumberReading.format(360, input.get(reading.decimals()).intValue()));
    }

    @Override
    Rectangle2D textArea(StyleInput input, double width, double height) {
        return new Rectangle2D.Double(0, 0, width - dial(input, width, height) - GAP, height);
    }

    @Override
    void paintGraphic(Graphics2D g, StyleInput input, double width, double height) {
        double size = dial(input, width, height);
        double radius = size / 2;
        double ring = input.get(RING_WIDTH);
        double angle = reading.value(input);
        boolean known = Double.isFinite(angle);
        Graphics2D dial = Drawing.unflipped(g, width - size, size);
        dial.translate(width - radius, height / 2);
        Drawing.arc(dial, radius - ring / 2, 0, 360, ring, BasicStroke.CAP_BUTT, input.color(track));

        Graphics2D card = (Graphics2D) dial.create();
        card.rotate(known && !wind ? Math.toRadians(-angle) : 0);
        if (input.get(MARKS)) {
            for (int mark = 90; mark < 360; mark += 90) {
                Drawing.tick(card, mark, radius - ring, radius, 3, input.color(text));
            }
        }
        if (known || wind) {
            // North is a piece of the ring, so it cannot be mistaken for the direction itself.
            Drawing.arc(card, radius - ring / 2, -13, 26, ring, BasicStroke.CAP_BUTT, input.color(accent));
        }
        card.dispose();

        if (known) {
            paintDirection(dial, input, wind ? angle : 0, radius - ring);
        }
        dial.dispose();
    }

    /** The nose of the aircraft at the top, or an arrow that blows in from the side of the wind. */
    private void paintDirection(Graphics2D dial, StyleInput input, double angle, double radius) {
        Color color = input.color(text);
        double size = radius * 0.34;
        double x = Math.sin(Math.toRadians(angle));
        double y = -Math.cos(Math.toRadians(angle));
        double tip = wind ? radius - 3 - size : radius - 3;
        Drawing.pointer(dial, x * tip, y * tip, size, wind ? angle + 180 : angle, color);
        if (input.get(NAME)) {
            String name = Compass.name((int) Math.round(reading.value(input) / 45) * 45);
            // Away from the pointer, so both have room.
            Lettering.of(input.get(font), radius * 0.62)
                    .drawCentered(dial, name, -x * radius * 0.22, -y * radius * 0.22, color);
        }
    }

    private static double dial(StyleInput input, double width, double height) {
        return Math.min(input.get(DIAL_SIZE), Math.min(height, width - GAP - 40));
    }
}
