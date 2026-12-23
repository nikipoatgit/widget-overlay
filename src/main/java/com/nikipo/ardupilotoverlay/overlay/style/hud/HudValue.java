package com.nikipo.ardupilotoverlay.overlay.style.hud;

import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.NumberReading;
import com.nikipo.ardupilotoverlay.overlay.style.Reading;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;

import java.awt.Color;
import java.awt.Graphics2D;

/**
 * A value with its unit, measured so that changing digits do not change the size of a widget.
 *
 * @param numberRoom width kept free for the number, at least for its usual digits
 * @param unitRoom   width of the unit and the gap before it, also while the value is missing
 */
record HudValue(Lettering font, Lettering unitFont, String text, String unit, double unitGap, double numberRoom,
                double unitRoom) {

    /** @param digits usual number of digits before the decimal point */
    static HudValue of(Reading reading, StyleInput input, String fontName, double size, int digits) {
        String usual = "";
        String usualUnit = "";
        if (reading instanceof NumberReading number) {
            int decimals = input.get(number.decimals()).intValue();
            usual = "0".repeat(digits) + (decimals > 0 ? "." + "0".repeat(decimals) : "");
            usualUnit = input.units().unitFor(input.get(number.unit())).strip();
        }
        // The degree sign belongs directly to its number, at the same size.
        boolean degrees = usualUnit.startsWith("°");
        Lettering font = Lettering.of(fontName, size);
        Lettering unitFont = Lettering.of(fontName, degrees ? size : Math.max(20, size * 0.5));
        double gap = degrees ? 0 : size * 0.16;
        // Pairs of numbers would drift apart with three wide spaces.
        String text = reading.text(input).replace("   ", "  ");
        return new HudValue(font, unitFont, text, reading.unit(input), gap,
                Math.max(font.width(usual), font.width(text)),
                usualUnit.isEmpty() ? 0 : gap + unitFont.width(usualUnit));
    }

    double width() {
        return numberRoom + unitRoom;
    }

    /** Width with the number in the middle: a degree sign needs the same room on the other side. */
    double balancedWidth() {
        return width() + (unitGap == 0 ? unitRoom : 0);
    }

    double height() {
        return font.capitalHeight();
    }

    /** @param align where the text is within its room: 0 left, 0.5 in the middle, 1 right */
    void draw(Graphics2D g, double x, double middleY, double align, Color color, Color unitColor) {
        double start = x + align * (width() - textWidth());
        double baseline = middleY + height() / 2;
        font.drawWithUnit(g, text, start, baseline, color, unitFont, unit, unitGap, unitGap == 0 ? color : unitColor);
    }

    void drawCentered(Graphics2D g, double x, double middleY, Color color, Color unitColor) {
        double visible = unitGap == 0 ? font.width(text) : textWidth();
        draw(g, x - visible / 2, middleY, 0, color, unitColor);
    }

    /** Width of what is shown now. */
    double textWidth() {
        return font.width(text) + (unit.isEmpty() ? 0 : unitGap + unitFont.width(unit));
    }
}
