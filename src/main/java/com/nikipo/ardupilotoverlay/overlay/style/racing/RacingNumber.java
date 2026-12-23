package com.nikipo.ardupilotoverlay.overlay.style.racing;

import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.Limits;
import com.nikipo.ardupilotoverlay.overlay.style.NumberReading;
import com.nikipo.ardupilotoverlay.overlay.style.Reading;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;

import java.awt.Color;
import java.awt.Graphics2D;

/** A value with a smaller unit behind it. Its room is chosen so that it does not change with the value. */
record RacingNumber(String value, String unit, Lettering valueFont, Lettering unitFont, double room) {

    private static final double UNIT_GAP = 7;

    /** @param limits the ends of the scale, whose texts must fit as well; null if there are none */
    static RacingNumber of(Reading reading, Limits limits, StyleInput input, double size) {
        String value = reading.text(input);
        String unit = reading.unit(input);
        Lettering valueFont = Lettering.of(input.get(RacingStyle.FONT), size);
        // The degree sign belongs directly to its number, at the same size.
        Lettering unitFont = Lettering.of(input.get(RacingStyle.FONT), unit.startsWith("°") ? size : size * 0.46);
        double room = valueFont.width(value);
        if (limits != null && reading instanceof NumberReading number) {
            int decimals = input.get(number.decimals()).intValue();
            for (int end = 0; end <= 1; end++) {
                room = Math.max(room, valueFont.width(NumberReading.format(limits.valueAt(input, end), decimals)));
            }
        }
        return new RacingNumber(value, unit, valueFont, unitFont, room);
    }

    /** Smaller, if it would not fit otherwise. */
    RacingNumber fitted(double maxWidth) {
        if (width() <= maxWidth) {
            return this;
        }
        double factor = maxWidth / width();
        return new RacingNumber(value, unit, valueFont.resized(factor), unitFont.resized(factor), room * factor);
    }

    RacingNumber withoutUnit() {
        return new RacingNumber(value, "", valueFont, unitFont, room);
    }

    double height() {
        return valueFont.capitalHeight();
    }

    /** Including the unit. */
    double width() {
        return room + unitWidth();
    }

    void draw(Graphics2D g, double x, double baseline, Color color) {
        valueFont.drawWithUnit(g, value, x, baseline, color, unitFont, unit, unitGap(), color);
    }

    void drawRight(Graphics2D g, double right, double baseline, Color color) {
        draw(g, right - unitWidth() - valueFont.width(value), baseline, color);
    }

    private double unitWidth() {
        return unit.isEmpty() ? 0 : unitGap() + unitFont.width(unit);
    }

    private double unitGap() {
        return unit.startsWith("°") ? 0 : UNIT_GAP;
    }
}
