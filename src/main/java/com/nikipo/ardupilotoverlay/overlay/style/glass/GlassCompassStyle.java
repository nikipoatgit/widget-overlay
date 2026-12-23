package com.nikipo.ardupilotoverlay.overlay.style.glass;

import com.nikipo.ardupilotoverlay.overlay.style.Compass;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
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
import java.util.ArrayList;
import java.util.List;

/** A glass disc with a compass card. The card turns with the heading; for the wind a mark on the rim shows its origin. */
final class GlassCompassStyle extends GlassStyle {

    private static final String ID = "glassCompass";
    private static final NumberProperty STEP =
            new NumberProperty(key(ID, "step"), "Mark every (°)", 10.0, 5, 45, 5, Section.SCALE);
    private static final FlagProperty LETTERS =
            new FlagProperty(key(ID, "letters"), "N, E, S and W", true, Section.DETAILS);
    private static final NumberProperty VALUE_SIZE =
            new NumberProperty(key(ID, "valueSize"), "Value size", 38.0, 16, 80, 2, Section.TEXT);
    private static final ColorProperty NORTH =
            new ColorProperty(key(ID, "north"), "North", ICE, Section.COLORS);

    private static final double RADIUS = 116;
    /** The band outside of it belongs to the mark. */
    private static final double CARD = 100;

    private final NumberReading reading;
    private final boolean wind;

    GlassCompassStyle(Subject subject) {
        super(ID, subject.kind() == Subject.Kind.WIND_DIRECTION ? "Wind disc" : "Compass disc", GlassSurface.disc(4));
        this.reading = subject.number();
        this.wind = subject.kind() == Subject.Kind.WIND_DIRECTION;
    }

    @Override
    protected boolean canFlip() {
        return false;
    }

    @Override
    List<StyleProperty<?>> ownProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(reading.properties());
        all.addAll(List.of(SHOW_LABEL, Drawing.TEXT, LABEL_COLOR, ACCENT, NORTH, VALUE_SIZE, STEP, LETTERS));
        return all;
    }

    @Override
    boolean ownApplies(StyleProperty<?> property, StyleInput input) {
        return property != reading.label() || input.get(SHOW_LABEL);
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
        paintCard(g, input, known && !wind ? -value : 0, known ? 1 : 0.4);
        if (known) {
            paintMark(g, input, wind ? value : 0);
        }

        String text = reading.text(input) + reading.unit(input);
        lettering(input, input.get(VALUE_SIZE)).fitting(text, 1.08 * CARD)
                .drawCentered(g, text, 0, input.get(SHOW_LABEL) ? -7 : 0, input.color(Drawing.TEXT));
        if (input.get(SHOW_LABEL)) {
            String label = input.get(reading.label());
            label(label, 17, 0.95 * CARD).drawCentered(g, label, 0, 26, input.color(LABEL_COLOR));
        }
    }

    /** Letters stay upright, so they can be read at any angle. */
    private void paintCard(Graphics2D g, StyleInput input, double rotation, double strength) {
        int step = Compass.step(input, STEP);
        for (int degrees = 0; degrees < 360; degrees += step) {
            boolean main = degrees % 90 == 0;
            Color color = degrees == 0 ? input.color(NORTH)
                    : main ? input.color(Drawing.TEXT) : Drawing.faded(input.color(LABEL_COLOR), 0.7);
            Drawing.tick(g, degrees + rotation, CARD - (main ? 14 : 9), CARD, main ? 4 : 2.5,
                    Drawing.faded(color, strength));
        }
        if (input.get(LETTERS)) {
            for (int degrees = 0; degrees < 360; degrees += 90) {
                double angle = Math.toRadians(degrees + rotation);
                lettering(input, 21).drawCentered(g, Compass.name(degrees), Math.sin(angle) * (CARD - 31),
                        -Math.cos(angle) * (CARD - 31),
                        Drawing.faded(input.color(degrees == 0 ? NORTH : Drawing.TEXT), strength));
            }
        }
    }

    /** A short arc on the rim with a tip that points inwards, where the aircraft is. */
    private static void paintMark(Graphics2D g, StyleInput input, double angle) {
        Color color = input.color(ACCENT);
        Drawing.arc(g, RADIUS - 4, angle - 10, 20, 6, BasicStroke.CAP_ROUND, color);
        Graphics2D tip = (Graphics2D) g.create();
        tip.rotate(Math.toRadians(angle));
        Drawing.pointer(tip, 0, -CARD + 3, 15, 180, color);
        tip.dispose();
    }
}
