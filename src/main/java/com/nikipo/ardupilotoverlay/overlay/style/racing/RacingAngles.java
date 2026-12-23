package com.nikipo.ardupilotoverlay.overlay.style.racing;

import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.NumberReading;
import com.nikipo.ardupilotoverlay.overlay.widget.Attitude;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;

import java.awt.Graphics2D;

/** Roll and pitch as numbers with small captions, for the racing styles that show the attitude. */
final class RacingAngles {

    private static final double LABEL_SPACE = 10;

    private RacingAngles() {
    }

    /** Roll without a sign, followed by the side of the lower wing. */
    static void paintRoll(Graphics2D g, StyleInput input, Attitude attitude, double x, double baseline, double size) {
        String side = attitude == null || Math.round(attitude.roll()) == 0 ? "" : attitude.roll() < 0 ? " L" : " R";
        paint(g, input, "ROLL", attitude == null ? Double.NaN : Math.abs(attitude.roll()), side, x, baseline, size);
    }

    static void paintPitch(Graphics2D g, StyleInput input, Attitude attitude, double x, double baseline, double size) {
        paint(g, input, "PITCH", attitude == null ? Double.NaN : attitude.pitch(), "", x, baseline, size);
    }

    /** Height of a caption and its number. */
    static double height(StyleInput input, double size) {
        return Lettering.of(input.get(RacingStyle.FONT), size).capitalHeight() + LABEL_SPACE
                + Lettering.label(input.get(RacingStyle.LABEL_SIZE)).capitalHeight();
    }

    private static void paint(Graphics2D g, StyleInput input, String label, double angle, String side,
                              double x, double baseline, double size) {
        Lettering font = Lettering.of(input.get(RacingStyle.FONT), size);
        Lettering sideFont = Lettering.of(input.get(RacingStyle.FONT), size * 0.55);
        Lettering labelFont = Lettering.label(input.get(RacingStyle.LABEL_SIZE));
        String text = NumberReading.format(angle, 0);
        // Centred without the signs around it, so the digits keep their place.
        double left = x - font.width(text.replace("-", "")) / 2 - (text.startsWith("-") ? font.width("-") : 0);
        String number = Double.isFinite(angle) ? text + "°" : text;
        font.drawWithUnit(g, number, left, baseline, input.color(Drawing.TEXT),
                sideFont, side, 0, input.color(Drawing.TEXT));
        labelFont.draw(g, label, x - labelFont.width(label) / 2, baseline - font.capitalHeight() - LABEL_SPACE,
                input.color(RacingStyle.LABEL_COLOR));
    }
}
