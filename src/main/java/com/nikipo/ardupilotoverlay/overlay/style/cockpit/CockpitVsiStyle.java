package com.nikipo.ardupilotoverlay.overlay.style.cockpit;

import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.NumberReading;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Graphics2D;
import java.awt.geom.Line2D;
import java.util.List;

/** A vertical speed scale whose needle turns around a far point; small speeds get more room on the scale. */
final class CockpitVsiStyle extends CockpitStyle {

    private static final String ID = "cockpitVsi";
    private static final NumberProperty RANGE =
            new NumberProperty(key(ID, "range"), "Range (±)", 10.0, 1, 1000, 1, Section.SCALE, "m/s");
    private static final NumberProperty CURVE =
            new NumberProperty(key(ID, "curve"), "More room for small values (%)", 40.0, 0, 70, 5, Section.SCALE);
    private static final NumberProperty HEIGHT =
            new NumberProperty(key(ID, "height"), "Height", 310.0, 160, 900, 10, Section.LAYOUT);
    private static final NumberProperty NEEDLE_WIDTH =
            new NumberProperty(key(ID, "needleWidth"), "Needle width", 5.0, 2, 12, 1, Section.DETAILS);
    private static final NumberProperty VALUE_SIZE =
            new NumberProperty(key(ID, "valueSize"), "Value size", 32.0, 16, 38, 2, Section.TEXT);
    private static final FlagProperty NUMBERS =
            new FlagProperty(key(ID, "numbers"), "Scale numbers", true, Section.DETAILS);

    private static final double WIDTH = 144;
    /** Room for the label above the scale, and for value and unit below it. */
    private static final double HEADER = 46;
    private static final double FOOTER = 78;
    private static final double SCALE_X = 58;
    /** Where the needle turns, outside of the instrument. */
    private static final double PIVOT_X = WIDTH + 45;
    /** Marks at these parts of the range. */
    private static final double[] MARKS = {0.1, 0.2, 0.5, 1};

    CockpitVsiStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Vertical speed needle", PanelLook.box(GLASS, 8, 0), subject);
    }

    @Override
    List<StyleProperty<?>> instrumentProperties() {
        return List.of(RANGE, CURVE, HEIGHT, ACCENT, NEEDLE_WIDTH, VALUE_SIZE, NUMBERS);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(WIDTH, input.get(HEIGHT));
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        double height = input.get(HEIGHT);
        paintText(g, input, height);
        double half = (height - HEADER - FOOTER) / 2;
        g.translate(0, HEADER + half);
        paintMark(g, input, 0, 0);
        for (double mark : MARKS) {
            paintMark(g, input, mark, -scaled(input, mark) * half);
            paintMark(g, input, mark, scaled(input, mark) * half);
        }
        double value = reading.value(input);
        if (Double.isFinite(value)) {
            double part = Drawing.fraction(Math.abs(value), 0, input.get(RANGE));
            double tipY = -Math.signum(value) * scaled(input, part) * half;
            double tipX = SCALE_X + 12;
            double endX = WIDTH - 6;
            double endY = tipY * (PIVOT_X - endX) / (PIVOT_X - tipX);
            Drawing.line(g, new Line2D.Double(tipX, tipY, endX, endY), input.color(ACCENT), input.get(NEEDLE_WIDTH));
        }
    }

    private void paintText(Graphics2D g, StyleInput input, double height) {
        String label = label(input);
        labelLettering(label, 19, WIDTH - 12).drawCentered(g, label, WIDTH / 2, 19, input.color(LABEL_COLOR));
        valueLettering(input, input.get(VALUE_SIZE), WIDTH - 24)
                .drawCentered(g, reading.text(input), WIDTH / 2, height - 47, input.color(TEXT));
        String unit = reading.unit(input);
        labelLettering(unit, 19, WIDTH - 24).drawCentered(g, unit, WIDTH / 2, height - 17, input.color(LABEL_COLOR));
    }

    private void paintMark(Graphics2D g, StyleInput input, double part, double y) {
        double value = part * input.get(RANGE);
        boolean main = part == 0 || part >= 0.5;
        Drawing.line(g, new Line2D.Double(SCALE_X - (main ? 10 : 4), y, SCALE_X + 6, y),
                input.color(TEXT), main ? 3 : 2);
        if (main && input.get(NUMBERS)) {
            Lettering font = lettering(input, 18);
            drawRight(g, font, NumberReading.format(value, value == Math.rint(value) ? 0 : 1), SCALE_X - 17,
                    y + font.capitalHeight() / 2, input.color(TEXT));
        }
    }

    /** Position on the scale from 0 to 1 for a part of the range. */
    private static double scaled(StyleInput input, double part) {
        return Math.pow(part, 1 - input.get(CURVE) / 100);
    }
}
