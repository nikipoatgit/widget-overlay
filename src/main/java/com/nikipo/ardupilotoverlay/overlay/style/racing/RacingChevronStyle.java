package com.nikipo.ardupilotoverlay.overlay.style.racing;

import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.Limits;
import com.nikipo.ardupilotoverlay.overlay.style.NumberReading;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.List;

/** Chevrons that light up away from the middle: upwards when climbing and downwards when sinking. */
final class RacingChevronStyle extends RacingStyle {

    private static final String ID = "racingChevrons";
    private static final ColorProperty UP = new ColorProperty(key(ID, "up"), "Climbing", ORANGE, Section.COLORS);
    private static final ColorProperty DOWN =
            new ColorProperty(key(ID, "down"), "Sinking", "#ffffffff", Section.COLORS);
    private static final NumberProperty COUNT =
            new NumberProperty(key(ID, "count"), "Chevrons each way", 3.0, 1, 10, 1, Section.DETAILS);
    private static final NumberProperty WIDTH =
            new NumberProperty(key(ID, "width"), "Chevron width", 60.0, 20, 160, 4, Section.DETAILS);
    private static final NumberProperty THICKNESS =
            new NumberProperty(key(ID, "thickness"), "Chevron thickness", 9.0, 2, 24, 1, Section.DETAILS);
    private static final NumberProperty VALUE_SIZE =
            new NumberProperty(key(ID, "valueSize"), "Value size", 66.0, 20, 160, 2, Section.TEXT);

    /** Height of the tip of a chevron compared with its width. */
    private static final double RISE = 0.24;
    private static final double SPACE = 6;
    private static final double MIDDLE = 10;
    private static final double COLUMN_GAP = 20;
    private static final double LABEL_SPACE = 11;

    private final NumberReading reading;
    private final Limits limits;

    RacingChevronStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Chevrons", plate());
        this.reading = subject.number();
        this.limits = new Limits(subject);
    }

    @Override
    protected List<StyleProperty<?>> styleProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(reading.properties());
        all.addAll(limits.properties());
        all.addAll(List.of(SHOW_LABEL, UP, DOWN, TRACK, Drawing.TEXT, LABEL_COLOR, COUNT, WIDTH, THICKNESS, VALUE_SIZE,
                LABEL_SIZE));
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return property != reading.label() && property != LABEL_SIZE && property != LABEL_COLOR
                || input.get(SHOW_LABEL);
    }

    @Override
    Size uprightSize(StyleInput input) {
        RacingNumber number = number(input);
        double label = input.get(SHOW_LABEL) ? labelFont(input).width(input.get(reading.label())) : 0;
        double chevrons = 2 * (MIDDLE + input.get(COUNT) * step(input) - SPACE + input.get(WIDTH) * RISE);
        return new Size(input.get(WIDTH) + COLUMN_GAP + Math.max(label, number.width()),
                Math.max(chevrons, textHeight(input)));
    }

    @Override
    void paintUpright(Graphics2D g, StyleInput input) {
        double middle = uprightSize(input).height() / 2;
        double value = reading.value(input);
        paintChevrons(g, input, middle, -1, limits.reach(input, value, true), input.color(UP));
        paintChevrons(g, input, middle, 1, limits.reach(input, value, false), input.color(DOWN));
        paintTexts(g, input, middle);
    }

    /** @param direction -1 for the upper half and 1 for the lower one */
    private static void paintChevrons(Graphics2D g, StyleInput input, double middle, int direction,
                                      double fraction, Color color) {
        double half = input.get(WIDTH) / 2;
        double rise = input.get(WIDTH) * RISE;
        double thickness = input.get(THICKNESS);
        double lit = fraction * input.get(COUNT);
        for (int i = 0; i < input.get(COUNT); i++) {
            Graphics2D upright = RacingSlant.upright(g, input, half, middle + direction * (MIDDLE + i * step(input)));
            upright.scale(1, direction);
            Path2D chevron = new Path2D.Double();
            chevron.moveTo(-half, 0);
            chevron.lineTo(0, rise);
            chevron.lineTo(half, 0);
            chevron.lineTo(half, thickness);
            chevron.lineTo(0, rise + thickness);
            chevron.lineTo(-half, thickness);
            chevron.closePath();
            upright.setColor(Drawing.mix(input.color(TRACK), color, lit - i));
            upright.fill(chevron);
            upright.dispose();
        }
    }

    private void paintTexts(Graphics2D g, StyleInput input, double middle) {
        double right = uprightSize(input).width();
        double top = middle - textHeight(input) / 2;
        if (input.get(SHOW_LABEL)) {
            Lettering font = labelFont(input);
            String label = input.get(reading.label());
            font.draw(g, label, right - font.width(label), top + font.capitalHeight(), input.color(LABEL_COLOR));
        }
        number(input).drawRight(g, right, top + textHeight(input), input.color(Drawing.TEXT));
    }

    private static double step(StyleInput input) {
        return input.get(THICKNESS) + SPACE;
    }

    private RacingNumber number(StyleInput input) {
        return RacingNumber.of(reading, limits, input, input.get(VALUE_SIZE));
    }

    private Lettering labelFont(StyleInput input) {
        return Lettering.label(input.get(LABEL_SIZE));
    }

    private double textHeight(StyleInput input) {
        return number(input).height()
                + (input.get(SHOW_LABEL) ? labelFont(input).capitalHeight() + LABEL_SPACE : 0);
    }
}
