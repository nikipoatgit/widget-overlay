package com.nikipo.ardupilotoverlay.overlay.style.glass;

import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.Reading;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;

import java.awt.Color;
import java.awt.Graphics2D;

/** A number with a smaller unit behind it, measured so that styles can place it. */
record GlassValue(Lettering font, Lettering unitFont, String text, String unit, double gap) {

    private static final double UNIT_SIZE = 0.52;

    static GlassValue of(Reading reading, StyleInput input, Lettering font) {
        String unit = reading.unit(input);
        // The degree sign belongs directly to its number, at the same size.
        boolean degrees = unit.startsWith("°");
        double size = font.font().getSize2D();
        Lettering unitFont = degrees ? font
                : new Lettering(font.font().deriveFont((float) (size * UNIT_SIZE)), font.tracking());
        return new GlassValue(font, unitFont, reading.text(input), unit, degrees || unit.isEmpty() ? 0 : size * 0.14);
    }

    /** The same value in a smaller font if it would be wider than the room for it. */
    static GlassValue fitting(Reading reading, StyleInput input, Lettering font, double room) {
        double width = of(reading, input, font).width();
        double size = font.font().getSize2D() * Math.min(1, room / width);
        return of(reading, input, new Lettering(font.font().deriveFont((float) size), font.tracking()));
    }

    double width() {
        return font.width(text) + gap + unitFont.width(unit);
    }

    double height() {
        return font.capitalHeight();
    }

    void draw(Graphics2D g, double x, double baseline, Color color) {
        font.drawWithUnit(g, text, x, baseline, color, unitFont, unit, gap, color);
    }
}
