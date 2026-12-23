package com.nikipo.ardupilotoverlay.overlay.style.racing;

import com.nikipo.ardupilotoverlay.overlay.style.BaseStyle;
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

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

/** A rev counter: a ring of growing segments with a limit zone, and a large number in its open corner. */
final class RacingTachStyle extends BaseStyle {

    private static final String ID = "racingTach";
    private static final NumberProperty SEGMENTS =
            new NumberProperty(key(ID, "segments"), "Segments", 40.0, 10, 90, 5, Section.DETAILS);
    private static final NumberProperty THICKNESS =
            new NumberProperty(key(ID, "thickness"), "Ring width", 22.0, 6, 40, 2, Section.DETAILS);
    private static final FlagProperty GROWING =
            new FlagProperty(key(ID, "growing"), "Ring grows towards the end", true, Section.DETAILS);
    private static final NumberProperty VALUE_SIZE =
            new NumberProperty(key(ID, "valueSize"), "Value size", 76.0, 30, 120, 2, Section.TEXT);

    private static final double RADIUS = 116;
    private static final double START = -135;
    private static final double SWEEP = 225;
    /** The part of a segment's room that stays empty. */
    private static final double GAP = 0.3;
    private static final double VALUE_LEFT = -32;
    private static final double VALUE_RIGHT = 96;
    private static final double VALUE_BASELINE = 72;

    private final NumberReading reading;
    private final RacingScale scale;

    RacingTachStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Rev counter", PanelLook.disc(RacingStyle.PLATE, 10));
        this.reading = subject.number();
        this.scale = new RacingScale(subject);
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(reading.properties());
        all.addAll(scale.properties());
        all.addAll(List.of(RacingStyle.SHOW_LABEL, Drawing.TEXT, RacingStyle.LABEL_COLOR, SEGMENTS, THICKNESS, GROWING,
                RacingStyle.FONT, VALUE_SIZE, RacingStyle.LABEL_SIZE, RacingSlant.ANGLE));
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        if (property == reading.label() || property == RacingStyle.LABEL_SIZE) {
            return input.get(RacingStyle.SHOW_LABEL);
        }
        return scale.applies(property, input);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(2 * RADIUS, 2 * RADIUS);
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        g.translate(RADIUS, RADIUS);
        paintRing(g, input);
        if (input.get(RacingScale.NUMBERS)) {
            paintNumbers(g, input);
        }
        paintValue(g, input);
        if (input.get(RacingStyle.SHOW_LABEL)) {
            String label = input.get(reading.label());
            RacingStyle.labelFont(input, label, 118).drawCentered(g, label, 0, -29,
                    input.color(RacingStyle.LABEL_COLOR));
        }
    }

    private void paintRing(Graphics2D g, StyleInput input) {
        int count = input.get(SEGMENTS).intValue();
        double step = SWEEP / count;
        for (int i = 0; i < count; i++) {
            double part = input.get(GROWING) ? 0.35 + 0.65 * scale.distanceFromZero(input, i, count) : 1;
            double from = START + i * step;
            RacingRing.segment(g, from, from + step * (1 - GAP), RADIUS - input.get(THICKNESS) * part, RADIUS,
                    scale.segment(input, reading.value(input), i, count));
        }
    }

    private void paintNumbers(Graphics2D g, StyleInput input) {
        int divisions = scale.divisions(input);
        double radius = RADIUS - input.get(THICKNESS) - 17;
        for (int i = 0; i <= divisions; i++) {
            double angle = START + SWEEP * i / divisions;
            Lettering.label(17).drawCentered(g, scale.number(input, i), RacingRing.x(angle, radius),
                    RacingRing.y(angle, radius), input.color(RacingStyle.LABEL_COLOR));
        }
    }

    /** The unit stands below the number, because the number needs the whole width. */
    private void paintValue(Graphics2D g, StyleInput input) {
        Color color = input.color(Drawing.TEXT);
        RacingNumber number = RacingNumber.of(reading, scale.limits(), input, input.get(VALUE_SIZE))
                .withoutUnit().fitted(VALUE_RIGHT - VALUE_LEFT);
        Graphics2D slanted = RacingSlant.slanted(g, input, 0, VALUE_BASELINE);
        number.drawRight(slanted, VALUE_RIGHT - 14, 0, color);
        Lettering unit = Lettering.of(input.get(RacingStyle.FONT), 26);
        String text = reading.unit(input);
        unit.draw(slanted, text, VALUE_RIGHT - 14 - unit.width(text), 27, color);
        slanted.dispose();
    }
}
