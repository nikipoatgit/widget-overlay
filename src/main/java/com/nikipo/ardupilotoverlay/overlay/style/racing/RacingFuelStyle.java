package com.nikipo.ardupilotoverlay.overlay.style.racing;

import com.nikipo.ardupilotoverlay.overlay.style.BaseStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.LevelColors;
import com.nikipo.ardupilotoverlay.overlay.style.Limits;
import com.nikipo.ardupilotoverlay.overlay.style.NumberReading;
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
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.List;

/** A fuel gauge from E to F with a needle and a reserve zone. */
final class RacingFuelStyle extends BaseStyle {

    private static final String ID = "racingFuel";
    private static final LevelColors COLORS = RacingCellsStyle.COLORS;
    private static final ColorProperty NEEDLE =
            new ColorProperty(key(ID, "needle"), "Needle", RacingStyle.ORANGE, Section.COLORS);
    private static final NumberProperty SEGMENTS =
            new NumberProperty(key(ID, "segments"), "Segments", 20.0, 5, 60, 1, Section.DETAILS);
    private static final NumberProperty THICKNESS =
            new NumberProperty(key(ID, "thickness"), "Arc width", 14.0, 4, 30, 2, Section.DETAILS);
    private static final FlagProperty LETTERS =
            new FlagProperty(key(ID, "letters"), "Show E and F", true, Section.DETAILS);
    private static final NumberProperty VALUE_SIZE =
            new NumberProperty(key(ID, "valueSize"), "Value size", 58.0, 20, 90, 2, Section.TEXT);

    private static final double RADIUS = 122;
    /** Angle of both ends of the arc. */
    private static final double END = 58;
    private static final double HALF_WIDTH = 118;
    private static final double VALUE_BASELINE = 36;
    private static final double HEIGHT = RADIUS + 64;

    private final NumberReading reading;
    private final Limits limits;

    RacingFuelStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Fuel gauge", RacingStyle.plate().hidden());
        this.reading = subject.number();
        this.limits = new Limits(subject);
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(reading.properties());
        all.addAll(limits.properties());
        all.addAll(COLORS.properties());
        all.addAll(List.of(RacingStyle.SHOW_LABEL, NEEDLE, Drawing.TEXT, RacingStyle.LABEL_COLOR, SEGMENTS, THICKNESS,
                LETTERS, RacingStyle.FONT, VALUE_SIZE, RacingStyle.LABEL_SIZE, RacingSlant.ANGLE));
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return property != reading.label() && property != RacingStyle.LABEL_SIZE && property != RacingStyle.LABEL_COLOR
                || input.get(RacingStyle.SHOW_LABEL);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(2 * HALF_WIDTH, input.get(RacingStyle.SHOW_LABEL) ? HEIGHT : RADIUS + VALUE_BASELINE + 4);
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        g.translate(HALF_WIDTH, RADIUS);
        double value = reading.value(input);
        double thickness = input.get(THICKNESS);
        int count = input.get(SEGMENTS).intValue();
        double step = 2 * END / count;
        for (int i = 0; i < count; i++) {
            double from = -END + i * step;
            RacingRing.segment(g, from, from + step * 0.72, RADIUS - thickness, RADIUS,
                    Drawing.faded(COLORS.of(input, (i + 0.5) / count), Double.isFinite(value) ? 1 : 0.35));
        }
        if (Double.isFinite(value)) {
            paintNeedle(g, (2 * limits.fraction(input, value) - 1) * END, RADIUS - thickness - 5, input.color(NEEDLE));
        }
        paintTexts(g, input);
    }

    /** A wedge that starts above the number. */
    private static void paintNeedle(Graphics2D g, double angle, double length, Color color) {
        Graphics2D rotated = (Graphics2D) g.create();
        rotated.rotate(Math.toRadians(angle));
        Path2D needle = new Path2D.Double();
        needle.moveTo(-1.5, -length);
        needle.lineTo(1.5, -length);
        needle.lineTo(5, -20);
        needle.lineTo(-5, -20);
        needle.closePath();
        rotated.setColor(color);
        rotated.fill(needle);
        rotated.dispose();
    }

    private void paintTexts(Graphics2D g, StyleInput input) {
        Graphics2D slanted = RacingSlant.slanted(g, input, 0, VALUE_BASELINE);
        RacingNumber number = RacingNumber.of(reading, limits, input, input.get(VALUE_SIZE)).fitted(1.7 * HALF_WIDTH);
        double width = number.valueFont().width(number.value()) + number.width() - number.room();
        number.draw(slanted, -width / 2, 0, input.color(Drawing.TEXT));
        slanted.dispose();
        if (input.get(LETTERS)) {
            Lettering font = Lettering.of(input.get(RacingStyle.FONT), 26);
            double x = RacingRing.x(END, RADIUS - 8);
            double y = RacingRing.y(END, RADIUS) + 34;
            font.drawCentered(g, "E", -x, y, input.color(Drawing.TEXT));
            font.drawCentered(g, "F", x, y, input.color(Drawing.TEXT));
        }
        if (input.get(RacingStyle.SHOW_LABEL)) {
            String label = input.get(reading.label());
            RacingStyle.labelFont(input, label, 2 * HALF_WIDTH).drawCentered(g, label, 0, 56,
                    input.color(RacingStyle.LABEL_COLOR));
        }
    }
}
