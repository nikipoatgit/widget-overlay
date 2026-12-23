package com.nikipo.ardupilotoverlay.overlay.style.racing;

import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.NumberReading;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/** A shift light bar: slanted segments that grow towards a limit zone, below a large number. */
final class RacingBarStyle extends RacingStyle {

    private static final String ID = "racingBar";
    private static final NumberProperty LENGTH =
            new NumberProperty(key(ID, "length"), "Bar length", 330.0, 150, 1000, 10, Section.LAYOUT);
    private static final NumberProperty HEIGHT =
            new NumberProperty(key(ID, "height"), "Bar height", 26.0, 6, 80, 2, Section.LAYOUT);
    private static final NumberProperty SEGMENTS =
            new NumberProperty(key(ID, "segments"), "Segments", 24.0, 4, 80, 2, Section.DETAILS);
    private static final NumberProperty GAP =
            new NumberProperty(key(ID, "gap"), "Gap (% of segment)", 28.0, 0, 70, 4, Section.DETAILS);
    private static final FlagProperty GROWING =
            new FlagProperty(key(ID, "growing"), "Bar grows towards the end", true, Section.DETAILS);
    private static final NumberProperty VALUE_SIZE =
            new NumberProperty(key(ID, "valueSize"), "Value size", 66.0, 20, 160, 2, Section.TEXT);

    private static final double BAR_SPACE = 12;
    private static final double NUMBER_SPACE = 9;
    private static final Lettering SCALE_FONT = Lettering.label(17);

    private final NumberReading reading;
    private final RacingScale scale;

    RacingBarStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Shift bar", plate());
        this.reading = subject.number();
        this.scale = new RacingScale(subject);
    }

    @Override
    protected List<StyleProperty<?>> styleProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(reading.properties());
        all.addAll(scale.properties());
        all.addAll(List.of(SHOW_LABEL, LENGTH, HEIGHT, Drawing.TEXT, LABEL_COLOR, SEGMENTS, GAP, GROWING,
                VALUE_SIZE, LABEL_SIZE));
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        if (property == reading.label() || property == LABEL_SIZE) {
            return input.get(SHOW_LABEL);
        }
        if (property == LABEL_COLOR) {
            return input.get(SHOW_LABEL) || input.get(RacingScale.NUMBERS);
        }
        return scale.applies(property, input);
    }

    @Override
    Size uprightSize(StyleInput input) {
        double numbers = input.get(RacingScale.NUMBERS) ? NUMBER_SPACE + SCALE_FONT.capitalHeight() : 0;
        return new Size(input.get(LENGTH), number(input).height() + BAR_SPACE + input.get(HEIGHT) + numbers);
    }

    @Override
    void paintUpright(Graphics2D g, StyleInput input) {
        RacingNumber number = number(input);
        number.draw(g, 0, number.height(), input.color(Drawing.TEXT));
        if (input.get(SHOW_LABEL)) {
            String label = input.get(reading.label());
            Lettering font = labelFont(input, label, input.get(LENGTH) - number.width() - 16);
            font.draw(g, label, input.get(LENGTH) - font.width(label), number.height(), input.color(LABEL_COLOR));
        }
        double bottom = number.height() + BAR_SPACE + input.get(HEIGHT);
        paintBar(g, input, bottom);
        if (input.get(RacingScale.NUMBERS)) {
            paintNumbers(g, input, bottom + NUMBER_SPACE + SCALE_FONT.capitalHeight());
        }
    }

    private RacingNumber number(StyleInput input) {
        return RacingNumber.of(reading, scale.limits(), input, input.get(VALUE_SIZE))
                .fitted(input.get(LENGTH) * 0.7);
    }

    private void paintBar(Graphics2D g, StyleInput input, double bottom) {
        int count = input.get(SEGMENTS).intValue();
        double gap = input.get(GAP) / 100;
        // The last segment ends exactly at the end of the bar.
        double step = input.get(LENGTH) / (count - gap);
        for (int i = 0; i < count; i++) {
            double height =
                    input.get(HEIGHT) * (input.get(GROWING) ? 0.4 + 0.6 * scale.distanceFromZero(input, i, count) : 1);
            g.setColor(scale.segment(input, reading.value(input), i, count));
            g.fill(new Rectangle2D.Double(i * step, bottom - height, step * (1 - gap), height));
        }
    }

    /** The first and last number line up with the ends of the bar. */
    private void paintNumbers(Graphics2D g, StyleInput input, double baseline) {
        int divisions = scale.divisions(input);
        for (int i = 0; i <= divisions; i++) {
            double part = (double) i / divisions;
            String text = scale.number(input, i);
            SCALE_FONT.draw(g, text, part * input.get(LENGTH) - (0.1 + 0.8 * part) * SCALE_FONT.width(text), baseline,
                    input.color(LABEL_COLOR));
        }
    }
}
