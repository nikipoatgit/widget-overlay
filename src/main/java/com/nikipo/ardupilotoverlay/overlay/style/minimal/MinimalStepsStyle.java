package com.nikipo.ardupilotoverlay.overlay.style.minimal;

import com.nikipo.ardupilotoverlay.overlay.style.Limits;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/** Thin upright lines that get taller, like the signal of a phone, beside the number. */
final class MinimalStepsStyle extends MinimalSymbolStyle {

    private static final String ID = "minimalSteps";
    private static final NumberProperty COUNT = new NumberProperty(key(ID, "count"), "Number of lines", 5.0, 2, 12, 1,
            Section.SCALE);
    private static final NumberProperty THICKNESS = new NumberProperty(key(ID, "thickness"), "Line thickness", 7.0,
            2, 20, 1, Section.DETAILS);

    private final Limits limits;
    private final MinimalFill fill;

    MinimalStepsStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Signal steps", subject, 70);
        this.limits = new Limits(subject);
        this.fill = new MinimalFill(subject);
    }

    @Override
    List<StyleProperty<?>> symbolProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(limits.properties());
        all.addAll(fill.properties());
        all.addAll(List.of(MinimalDrawing.TRACK, COUNT, THICKNESS));
        return all;
    }

    @Override
    double proportion() {
        return 1.05;
    }

    @Override
    void paintSymbol(Graphics2D g, StyleInput input, double width, double height) {
        double fraction = limits.fraction(input, reading.value(input));
        int count = input.get(COUNT).intValue();
        long lit = MinimalDrawing.lit(fraction, count);
        double thickness = Math.min(input.get(THICKNESS), width / count);
        for (int i = 0; i < count; i++) {
            double line = height * (0.25 + 0.75 * i / (count - 1));
            g.setColor(i < lit ? fill.of(input, fraction) : input.color(MinimalDrawing.TRACK));
            // Thinner when unlit, so the difference also shows on a bright picture.
            double lineWidth = i < lit ? thickness : thickness * 0.4;
            double middle = thickness / 2 + (width - thickness) * i / (count - 1);
            g.fill(new Rectangle2D.Double(middle - lineWidth / 2, height - line, lineWidth, line));
        }
    }
}
