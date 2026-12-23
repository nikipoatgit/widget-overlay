package com.nikipo.ardupilotoverlay.overlay.style.cards;

import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/** A card with a bar along its lower edge that shows where the value lies between its limits. */
final class CardsRangeStyle extends CardsTile {

    private static final String ID = "cardRange";
    private static final NumberProperty BAR_HEIGHT =
            new NumberProperty(key(ID, "barHeight"), "Bar height", 10.0, 2, 40, 1, Section.DETAILS);
    private static final NumberProperty BAR_GAP =
            new NumberProperty(key(ID, "barGap"), "Space above the bar", 16.0, 4, 60, 2, Section.DETAILS);

    private final CardsScale scale;
    private final NumberProperty parts;

    CardsRangeStyle(Subject subject, CardsTheme theme) {
        super(ID, "Range card", subject.number(), theme, WIDTH, HEIGHT, 52);
        scale = new CardsScale(subject, theme);
        // Levels are easier to count in cells, as people know them from batteries.
        boolean cells = subject.kind() == Subject.Kind.BATTERY || subject.kind() == Subject.Kind.SIGNAL;
        parts = new NumberProperty(key(ID, "parts"), "Bar parts", cells ? 10.0 : 1.0, 1, 20, 1, Section.SCALE);
    }

    @Override
    List<StyleProperty<?>> cardProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(scale.properties());
        all.addAll(List.of(BAR_HEIGHT, BAR_GAP, parts));
        return all;
    }

    @Override
    List<String> fittingTexts(StyleInput input) {
        return scale.outerTexts(input);
    }

    @Override
    Rectangle2D textArea(StyleInput input, double width, double height) {
        return new Rectangle2D.Double(0, 0, width,
                Math.max(20, height - input.get(BAR_HEIGHT) - input.get(BAR_GAP)));
    }

    @Override
    void paintGraphic(Graphics2D g, StyleInput input, double width, double height) {
        double bar = input.get(BAR_HEIGHT);
        CardsBar.paint(g, new Rectangle2D.Double(0, height - bar, width, bar), scale.start(input), scale.end(input),
                input.get(parts).intValue(), scale.color(input), scale.track(input));
    }
}
