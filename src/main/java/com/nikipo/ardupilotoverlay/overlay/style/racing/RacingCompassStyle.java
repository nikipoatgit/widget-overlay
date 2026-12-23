package com.nikipo.ardupilotoverlay.overlay.style.racing;

import com.nikipo.ardupilotoverlay.overlay.style.BaseStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Compass;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.NumberReading;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

/** The upper half of a compass ring made of segments. It turns against the heading, around a large number. */
final class RacingCompassStyle extends BaseStyle {

    private static final String ID = "racingCompass";
    private static final NumberProperty THICKNESS =
            new NumberProperty(key(ID, "thickness"), "Ring width", 12.0, 4, 30, 2, Section.DETAILS);
    private static final NumberProperty SEGMENT_STEP =
            new NumberProperty(key(ID, "segmentStep"), "Segment every (°)", 5.0, 3, 15, 1, Section.DETAILS);
    private static final NumberProperty LETTER_SIZE =
            new NumberProperty(key(ID, "letterSize"), "Direction size", 25.0, 14, 34, 1, Section.TEXT);
    private static final NumberProperty VALUE_SIZE =
            new NumberProperty(key(ID, "valueSize"), "Value size", 64.0, 20, 100, 2, Section.TEXT);

    private static final double RADIUS = 136;
    /** Room above the ring for the pointer. */
    private static final double TOP = 20;
    private static final double END = 84;
    private static final double LETTER_END = 68;
    private static final double HEIGHT = TOP + RADIUS + 24;

    private final NumberReading reading;

    RacingCompassStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Half compass", RacingStyle.plate().hidden());
        this.reading = subject.number();
    }

    @Override
    protected boolean canFlip() {
        return false;
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(reading.properties());
        all.addAll(List.of(RacingStyle.SHOW_LABEL, RacingStyle.ACCENT, Drawing.TEXT, RacingStyle.LABEL_COLOR,
                THICKNESS, SEGMENT_STEP, LETTER_SIZE, RacingStyle.FONT, VALUE_SIZE, RacingStyle.LABEL_SIZE,
                RacingSlant.ANGLE));
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return property != reading.label() && property != RacingStyle.LABEL_SIZE && property != RacingStyle.LABEL_COLOR
                || input.get(RacingStyle.SHOW_LABEL);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(2 * RADIUS, input.get(RacingStyle.SHOW_LABEL) ? HEIGHT : TOP + RADIUS);
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        g.translate(RADIUS, TOP + RADIUS);
        double heading = reading.value(input);
        paintRing(g, input, Double.isFinite(heading) ? heading : 0, Double.isFinite(heading));
        Drawing.pointer(g, 0, -RADIUS - 4, 15, 180, input.color(RacingStyle.ACCENT));

        Graphics2D slanted = RacingSlant.slanted(g, input, 0, -4);
        RacingNumber number = RacingNumber.of(reading, null, input, input.get(VALUE_SIZE)).fitted(170);
        // Centred without the degree sign, which looks more balanced.
        number.draw(slanted, -number.room() / 2, 0, input.color(Drawing.TEXT));
        slanted.dispose();
        if (input.get(RacingStyle.SHOW_LABEL)) {
            String label = input.get(reading.label());
            RacingStyle.labelFont(input, label, 2 * RADIUS).drawCentered(g, label, 0, 16,
                    input.color(RacingStyle.LABEL_COLOR));
        }
    }

    private static void paintRing(Graphics2D g, StyleInput input, double heading, boolean known) {
        double inner = RADIUS - input.get(THICKNESS);
        int step = Compass.step(input, SEGMENT_STEP);
        for (int angle = 0; angle < 360; angle += step) {
            double onScreen = onScreen(angle, heading);
            if (Math.abs(onScreen) < END) {
                RacingRing.segment(g, onScreen - step * 0.35, onScreen + step * 0.35, inner, RADIUS,
                        Drawing.faded(input.color(Drawing.TEXT), visibility(onScreen, END) * (known ? 1 : 0.35)));
            }
        }
        if (!known) {
            return;
        }
        Lettering font = Lettering.of(input.get(RacingStyle.FONT), input.get(LETTER_SIZE));
        for (int angle = 0; angle < 360; angle += 45) {
            double onScreen = onScreen(angle, heading);
            if (Math.abs(onScreen) < LETTER_END) {
                font.drawCentered(g, Compass.name(angle), RacingRing.x(onScreen, inner - 21),
                        RacingRing.y(onScreen, inner - 21),
                        Drawing.faded(input.color(angle == 0 ? RacingStyle.ACCENT : Drawing.TEXT),
                                visibility(onScreen, LETTER_END)));
            }
        }
    }

    /** From -180 to 180, where 0 is straight ahead. */
    private static double onScreen(double angle, double heading) {
        return Math.IEEEremainder(angle - heading, 360);
    }

    /** Fades out towards an angle on both sides. */
    private static double visibility(double onScreen, double end) {
        return Math.min(1, (end - Math.abs(onScreen)) / 20);
    }
}
