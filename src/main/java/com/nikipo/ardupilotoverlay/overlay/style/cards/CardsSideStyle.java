package com.nikipo.ardupilotoverlay.overlay.style.cards;

import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

/** A card with the value on the left and an upright graphic on the right: battery cells or signal bars. */
final class CardsSideStyle extends CardsTile {

    private static final String ID = "cardLevel";
    private static final double GAP = 18;

    private final boolean battery;
    private final CardsScale scale;
    private final NumberProperty graphicWidth;
    private final NumberProperty steps;

    CardsSideStyle(Subject subject, CardsTheme theme) {
        super(ID, subject.kind() == Subject.Kind.BATTERY ? "Battery card" : "Signal card", subject.number(), theme,
                WIDTH, HEIGHT, 60);
        battery = subject.kind() == Subject.Kind.BATTERY;
        scale = new CardsScale(subject, theme);
        graphicWidth = new NumberProperty(key(ID, "graphicWidth"), "Symbol width", battery ? 46.0 : 66.0, 20, 200, 2,
                Section.DETAILS);
        steps = new NumberProperty(key(ID, "steps"), "Symbol steps", 5.0, 2, 12, 1, Section.DETAILS);
    }

    @Override
    List<StyleProperty<?>> cardProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(scale.properties());
        all.addAll(List.of(graphicWidth, steps));
        return all;
    }

    @Override
    List<String> fittingTexts(StyleInput input) {
        return scale.outerTexts(input);
    }

    @Override
    Rectangle2D textArea(StyleInput input, double width, double height) {
        return new Rectangle2D.Double(0, 0, Math.max(40, width - input.get(graphicWidth) - GAP), height);
    }

    @Override
    void paintGraphic(Graphics2D g, StyleInput input, double width, double height) {
        double symbol = Math.min(input.get(graphicWidth), width - 40 - GAP);
        if (battery) {
            paintBattery(g, input, width - symbol, symbol, height);
        } else {
            paintSignal(g, input, width - symbol, symbol, height);
        }
    }

    private void paintBattery(Graphics2D g, StyleInput input, double x, double width, double height) {
        g.setColor(scale.end(input) >= 1 ? scale.color(input) : scale.track(input));
        g.fill(new RoundRectangle2D.Double(x + width * 0.3, 0, width * 0.4, 7, 5, 5));
        CardsBar.paint(g, new Rectangle2D.Double(x, 11, width, height - 11), 0, scale.end(input),
                input.get(steps).intValue(), scale.color(input), scale.track(input));
    }

    private void paintSignal(Graphics2D g, StyleInput input, double x, double width, double height) {
        int count = input.get(steps).intValue();
        double step = width / count;
        double bar = step * 0.68;
        for (int i = 0; i < count; i++) {
            double tall = height * (0.2 + 0.6 * i / (count - 1));
            g.setColor(scale.end(input) * count > i ? scale.color(input) : scale.track(input));
            // The last bar ends at the edge of the content.
            double left = x + width - bar - (count - 1 - i) * step;
            g.fill(new RoundRectangle2D.Double(left, height - tall, bar, tall, 6, 6));
        }
    }
}
