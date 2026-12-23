package com.nikipo.ardupilotoverlay.overlay.style.cockpit;

import com.nikipo.ardupilotoverlay.overlay.style.Compass;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.List;

/** A round compass. For a heading the card turns; for the wind an arrow shows where it comes from. */
final class CompassStyle extends CockpitStyle {

    private static final String ID = "compass";
    private static final ColorProperty NORTH = new ColorProperty("compass.north", "North", "#f2a07cff", Section.COLORS);
    private static final NumberProperty VALUE_SIZE =
            new NumberProperty(key(ID, "valueSize"), "Value size", 44.0, 20, 60, 2, Section.TEXT);
    private static final NumberProperty LETTER_SIZE =
            new NumberProperty(key(ID, "letterSize"), "Letter size", 26.0, 16, 34, 1, Section.TEXT);
    private static final NumberProperty TICK_STEP =
            new NumberProperty(key(ID, "tickStep"), "Mark every (°)", 10.0, 5, 45, 5, Section.SCALE);
    private static final FlagProperty NUMBERS =
            new FlagProperty(key(ID, "numbers"), "Numbers between letters", true, Section.DETAILS);

    private static final double RADIUS = 120;
    private static final double RIM = 6;
    /** Distance of the letters from the middle. */
    private static final double LETTERS = RADIUS - 37;

    private final boolean wind;

    CompassStyle(StyleCategory category, Subject subject) {
        super(category, ID, subject.kind() == Subject.Kind.HEADING ? "Compass" : "Wind compass",
                PanelLook.disc(GLASS, 0), subject);
        this.wind = subject.kind() == Subject.Kind.WIND_DIRECTION;
    }

    @Override
    protected boolean canFlip() {
        return false;
    }

    @Override
    List<StyleProperty<?>> instrumentProperties() {
        return List.of(ACCENT, NORTH, VALUE_SIZE, LETTER_SIZE, TICK_STEP, NUMBERS);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(2 * RADIUS, 2 * RADIUS);
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        g.translate(RADIUS, RADIUS);
        double value = reading.value(input);
        boolean known = Double.isFinite(value);
        paintCard(g, input, wind || !known ? 0 : -value, known ? 1 : 0.4);
        if (known) {
            // Lies on the rim: at the top for the nose, or where the wind comes from, blowing inwards.
            Graphics2D pointer = (Graphics2D) g.create();
            pointer.rotate(Math.toRadians(wind ? value : 0));
            Drawing.pointer(pointer, 0, -RADIUS + 27, 22, 180, input.color(ACCENT));
            pointer.dispose();
        }
        String label = label(input);
        double valueY = label.isEmpty() ? 0 : -5;
        valueLettering(input, input.get(VALUE_SIZE), 104)
                .drawCentered(g, reading.text(input) + reading.unit(input), 0, valueY, input.color(TEXT));
        labelLettering(label, 17, 92).drawCentered(g, label, 0, 29, input.color(LABEL_COLOR));
    }

    /** Letters stay upright, so they can be read at any angle. */
    private void paintCard(Graphics2D g, StyleInput input, double rotation, double strength) {
        int step = Compass.step(input, TICK_STEP);
        for (int degrees = 0; degrees < 360; degrees += step) {
            boolean main = degrees % 30 == 0;
            Drawing.tick(g, degrees + rotation, RADIUS - RIM, RADIUS - RIM - (main ? 14 : 8), main ? 3 : 2,
                    Drawing.faded(input.color(LABEL_COLOR), strength));
        }
        for (int degrees = 0; degrees < 360; degrees += 30) {
            boolean letter = degrees % 90 == 0;
            if (!letter && !input.get(NUMBERS)) {
                continue;
            }
            double angle = Math.toRadians(degrees + rotation);
            Color color = input.color(degrees == 0 ? NORTH : letter ? TEXT : LABEL_COLOR);
            // Without the last zero, as on real compass cards.
            String text = letter ? Compass.name(degrees) : String.valueOf(degrees / 10);
            lettering(input, input.get(LETTER_SIZE) * (letter ? 1 : 0.68)).drawCentered(g, text,
                    Math.sin(angle) * LETTERS, -Math.cos(angle) * LETTERS, Drawing.faded(color, strength));
        }
    }
}
