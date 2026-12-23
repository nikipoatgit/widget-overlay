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
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Graphics2D;
import java.awt.geom.Line2D;
import java.util.List;

/** A wide card with a compass band that slides past a fixed pointer. */
final class CardsHeadingStyle extends CardsWideTile {

    private static final String ID = "cardHeading";
    private static final NumberProperty VISIBLE =
            new NumberProperty(key(ID, "visible"), "Visible angle (°)", 150.0, 40, 360, 10, Section.SCALE);
    private static final NumberProperty STEP =
            new NumberProperty(key(ID, "step"), "Mark every (°)", 15.0, 5, 45, 5, Section.SCALE);
    private static final NumberProperty NUMBER_SIZE =
            new NumberProperty(key(ID, "numberSize"), "Direction size", 21.0, 10, 40, 1, Section.TEXT);
    private static final double MARK = 10;
    private static final double POINTER = 13;

    private final NumberReading reading;
    private final ColorProperty accent;
    private final ColorProperty marks;

    CardsHeadingStyle(Subject subject, CardsTheme theme) {
        super(ID, "Heading card", subject.number(), theme);
        reading = subject.number();
        accent = Drawing.accent(theme.accent());
        marks = new ColorProperty(key(ID, "marks"), "Marks", theme.label(), Section.COLORS);
    }

    @Override
    List<StyleProperty<?>> cardProperties() {
        return List.of(accent, marks, VISIBLE, STEP, NUMBER_SIZE);
    }

    @Override
    List<String> fittingTexts(StyleInput input) {
        return List.of(NumberReading.format(360, input.get(reading.decimals()).intValue()));
    }

    @Override
    double scaleHeight(StyleInput input) {
        return POINTER + MARK + 12 + letters(input).capitalHeight();
    }

    @Override
    void paintGraphic(Graphics2D card, StyleInput input, double width, double height) {
        Graphics2D g = Drawing.unflipped(card, 0, width);
        boolean known = Double.isFinite(reading.value(input));
        double heading = known ? reading.value(input) : 0;
        double top = height - scaleHeight(input) + POINTER;
        double half = input.get(VISIBLE) / 2;
        int step = Compass.step(input, STEP);
        for (int angle = (int) Math.ceil((heading - half) / step) * step; angle <= heading + half; angle += step) {
            double offset = (angle - heading) / half;
            // Clear at the ends, so marks do not pop in and out.
            double opacity = Math.min(1, (1 - Math.abs(offset)) * 3) * (known ? 1 : 0.35);
            double x = width / 2 * (1 + offset);
            Drawing.line(g, new Line2D.Double(x, top + 2, x, top + MARK),
                    Drawing.faded(input.color(marks), opacity), 2.5);
        }
        // Without a value only pale marks remain, because names would look like a direction.
        if (known) {
            paintDirections(g, input, heading, half, width, height);
            Drawing.pointer(g, width / 2, top - 3, POINTER, 180, input.color(accent));
        }
        g.dispose();
    }

    private void paintDirections(Graphics2D g, StyleInput input, double heading, double half, double width,
                                 double height) {
        Lettering letters = letters(input);
        for (int angle = (int) Math.ceil((heading - half) / 45) * 45; angle <= heading + half; angle += 45) {
            double offset = (angle - heading) / half;
            String name = Compass.name(angle);
            double x = width / 2 * (1 + offset) - letters.width(name) / 2;
            double opacity = Math.min(1, Math.max(0, (0.94 - Math.abs(offset)) * 4));
            letters.draw(g, name, x, height, Drawing.faded(input.color(text), opacity));
        }
    }

    private Lettering letters(StyleInput input) {
        return Lettering.of(input.get(font), input.get(NUMBER_SIZE));
    }
}
