package com.nikipo.ardupilotoverlay.overlay.style.classic;

import com.nikipo.ardupilotoverlay.overlay.style.BaseStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Compass;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ChoiceProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.List;

/** Ticks, letters and numbers of a compass. */
final class ClassicRose {

    static final ColorProperty NORTH = new ColorProperty("classic.north", "North", ClassicInk.ORANGE, Section.COLORS);
    private static final NumberProperty LETTER_SIZE =
            new NumberProperty("classic.letterSize", "Letter size", 27.0, 14, 44, 1, Section.TEXT);
    private static final double LONG_TICK = 13;
    private static final double SHORT_TICK = 7;
    /** Over this angle, a part of a compass fades out at its ends. */
    private static final double FADE = 9;

    private final ChoiceProperty numbers;
    private final NumberProperty tickWidth;

    ClassicRose(String id, String numbers) {
        this.numbers = new ChoiceProperty(BaseStyle.key(id, "numbers"), "Numbers", numbers,
                List.of("Degrees", "Tens", "None"), Section.SCALE);
        this.tickWidth = new NumberProperty(BaseStyle.key(id, "tickWidth"), "Tick width", 3.0, 1, 8, 1, Section.SCALE);
    }

    List<StyleProperty<?>> properties() {
        return List.of(ClassicInk.DARK.scale(), NORTH, numbers, tickWidth, LETTER_SIZE);
    }

    /** Draws the whole compass inside a radius around the origin. */
    void paint(Graphics2D g, StyleInput input, double radius, double top) {
        paint(g, input, radius, top, 1, 180, Double.NaN);
    }

    /** Draws the whole compass with north up. Letters make room for an arrow at a direction. */
    void paintAround(Graphics2D g, StyleInput input, double radius, double arrow) {
        paint(g, input, radius, 0, 1, 180, arrow);
    }

    /** Draws only a part of the compass, which ends at an angle on each side. */
    void paintPart(Graphics2D g, StyleInput input, double radius, double top, double stretch, double end) {
        paint(g, input, radius, top, stretch, end, Double.NaN);
    }

    /**
     * @param top     the direction that is straight up; without one (NaN) there are only faint ticks
     * @param stretch degrees on the picture for each degree of the compass
     * @param end     angle on each side where the compass ends
     * @param arrow   direction near which there is no text, or NaN
     */
    private void paint(Graphics2D g, StyleInput input, double radius, double top, double stretch, double end,
                       double arrow) {
        boolean known = Double.isFinite(top);
        Color ink = Drawing.faded(input.color(ClassicInk.DARK.scale()), known ? 1 : 0.35);
        double width = input.get(tickWidth);
        for (int direction = 0; direction < 360; direction += 5) {
            double angle = difference(direction, known ? top : 0) * stretch;
            if (Math.abs(angle) > end) {
                continue;
            }
            double visible = end >= 180 ? 1 : Math.min(1, (end - Math.abs(angle)) / FADE);
            boolean strong = direction % 10 == 0;
            Drawing.tick(g, angle, radius, radius - (strong ? LONG_TICK : SHORT_TICK), strong ? width : width * 0.7,
                    Drawing.faded(ink, strong ? visible : visible * 0.7));
            if (known && direction % 30 == 0) {
                double room = Double.isNaN(arrow) ? 1
                        : Math.max(0, Math.min(1, (Math.abs(difference(direction, arrow)) - 16) / 10));
                paintText(g, input, direction, angle, radius - LONG_TICK - 6,
                        Drawing.faded(direction == 0 ? input.color(NORTH) : ink, visible * room));
            }
        }
    }

    /** From one direction to another by the shorter way, from -180 to 180. */
    private static double difference(double direction, double from) {
        return Math.IEEEremainder(direction - from, 360);
    }

    /** Stands on the ring, so it turns with it. */
    private void paintText(Graphics2D g, StyleInput input, int direction, double angle, double radius, Color color) {
        boolean letter = direction % 90 == 0;
        if (!letter && input.get(numbers).equals("None")) {
            return;
        }
        String text = letter ? Compass.name(direction)
                : String.valueOf(input.get(numbers).equals("Tens") ? direction / 10 : direction);
        double size = input.get(LETTER_SIZE);
        Lettering font = Lettering.of(input.get(ClassicParts.FONT), letter ? size : size * 0.72);
        Graphics2D turned = (Graphics2D) g.create();
        turned.rotate(Math.toRadians(angle));
        font.draw(turned, text, -font.width(text) / 2, -radius + font.capitalHeight(), color);
        turned.dispose();
    }
}
