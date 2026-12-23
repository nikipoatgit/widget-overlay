package com.nikipo.ardupilotoverlay.overlay.style.broadcast;

import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.NumberReading;
import com.nikipo.ardupilotoverlay.overlay.style.Reading;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;

import java.awt.Color;
import java.awt.Graphics2D;

/**
 * A value with a smaller unit. Its width has room for the usual number of digits, so widgets keep their size.
 *
 * @param width of the room for value and unit
 */
record BroadcastFigure(String value, String unit, Lettering font, Lettering unitFont, double width) {

    private static final double UNIT_SIZE = 0.52;

    static BroadcastFigure of(Subject subject, StyleInput input, Lettering font) {
        Reading reading = subject.reading();
        String value = reading.text(input);
        if (!(reading instanceof NumberReading number)) {
            return new BroadcastFigure(value, "", font, font, font.width(value));
        }
        String unit = input.units().unitFor(input.get(number.unit())).strip();
        Lettering unitFont = isDegrees(unit) ? font
                : new Lettering(font.font().deriveFont((float) (font.font().getSize2D() * UNIT_SIZE)), 0);
        double digits = Math.max(font.width(value), font.width(widest(subject, number, input)));
        return new BroadcastFigure(value, reading.unit(input), font, unitFont,
                digits + unitWidth(unit, font, unitFont));
    }

    /** @param align where in the room the figure stands: 0 is left, 0.5 in the middle and 1 right */
    void draw(Graphics2D g, double x, double middle, double room, double align, Color color, Color unitColor) {
        double start = x + (room - font.width(value) - unitWidth(unit, font, unitFont)) * align;
        double baseline = middle + font.capitalHeight() / 2;
        font.drawWithUnit(g, value, start, baseline, color, unitFont, unit, gap(unit, font), unitColor);
    }

    private static String widest(Subject subject, NumberReading reading, StyleInput input) {
        boolean scale = subject.kind().hasScale();
        double largest = scale ? Math.max(Math.abs(subject.min()), Math.abs(subject.max()))
                : subject.kind() == Subject.Kind.NUMBER ? 9999 : 360;
        double shown = input.units().convert(largest, input.get(reading.unit()));
        return NumberReading.format(subject.min() < 0 ? -shown : shown, input.get(reading.decimals()).intValue());
    }

    private static double unitWidth(String unit, Lettering font, Lettering unitFont) {
        return unit.isEmpty() ? 0 : gap(unit, font) + unitFont.width(unit);
    }

    /** The degree sign belongs directly to its number. */
    private static double gap(String unit, Lettering font) {
        return isDegrees(unit) ? 0 : font.font().getSize2D() * 0.12;
    }

    private static boolean isDegrees(String unit) {
        return unit.startsWith("°");
    }
}
