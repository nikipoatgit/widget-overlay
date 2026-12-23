package com.nikipo.ardupilotoverlay.overlay.style.cards;

import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.NumberReading;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/** A wide card with a bar above a numbered scale. */
final class CardsScaleStyle extends CardsWideTile {

    private static final String ID = "cardScale";
    private static final NumberProperty BAR_HEIGHT =
            new NumberProperty(key(ID, "barHeight"), "Bar height", 10.0, 2, 40, 1, Section.DETAILS);
    private static final FlagProperty NUMBERS =
            new FlagProperty(key(ID, "numbers"), "Scale numbers", true, Section.SCALE);
    private static final NumberProperty NUMBER_SIZE =
            new NumberProperty(key(ID, "numberSize"), "Number size", 17.0, 10, 40, 1, Section.TEXT);
    private static final int MOST_DIVISIONS = 6;

    private final CardsScale scale;
    private final NumberProperty divisions;

    CardsScaleStyle(Subject subject, CardsTheme theme) {
        super(ID, "Scale card", subject.number(), theme);
        scale = new CardsScale(subject, theme);
        double count = Math.round((subject.max() - subject.min()) / subject.step());
        divisions = new NumberProperty(key(ID, "divisions"), "Scale divisions",
                count > MOST_DIVISIONS ? count / 2 : count, 1, 20, 1, Section.SCALE);
    }

    @Override
    List<StyleProperty<?>> cardProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(scale.properties());
        all.addAll(List.of(BAR_HEIGHT, NUMBERS, divisions, NUMBER_SIZE));
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return property == divisions || property == NUMBER_SIZE
                ? input.get(NUMBERS) : super.contentApplies(property, input);
    }

    @Override
    List<String> fittingTexts(StyleInput input) {
        return scale.outerTexts(input);
    }

    @Override
    double scaleHeight(StyleInput input) {
        return input.get(BAR_HEIGHT) + (input.get(NUMBERS) ? 10 + numbers(input).capitalHeight() : 0);
    }

    @Override
    void paintGraphic(Graphics2D g, StyleInput input, double width, double height) {
        double bar = input.get(BAR_HEIGHT);
        CardsBar.paint(g, new Rectangle2D.Double(0, height - scaleHeight(input), width, bar), scale.start(input),
                scale.end(input), 1, scale.color(input), scale.track(input));
        if (!input.get(NUMBERS)) {
            return;
        }
        Lettering letters = numbers(input);
        int count = input.get(divisions).intValue();
        for (int i = 0; i <= count; i++) {
            double fraction = (double) i / count;
            double value = scale.valueAt(input, fraction);
            String number = NumberReading.format(value, value == Math.rint(value) ? 0 : 1);
            // The outer numbers line up with the ends of the bar.
            letters.draw(g, number, fraction * (width - letters.width(number)), height, input.color(label));
        }
    }

    private Lettering numbers(StyleInput input) {
        return Lettering.of(input.get(font), input.get(NUMBER_SIZE));
    }
}
