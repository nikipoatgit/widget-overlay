package com.nikipo.ardupilotoverlay.overlay.style.minimal;

import com.nikipo.ardupilotoverlay.overlay.style.BaseStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Limits;
import com.nikipo.ardupilotoverlay.overlay.style.NumberReading;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ChoiceProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

/** A large number above a row of dots, of which as many are lit as the value is high. */
final class MinimalDotsStyle extends BaseStyle {

    private static final String ID = "minimalDots";
    private static final NumberProperty COUNT = new NumberProperty(key(ID, "count"), "Number of dots", 10.0, 2, 40, 1,
            Section.SCALE);
    private static final NumberProperty DOT_SIZE = new NumberProperty(key(ID, "dotSize"), "Dot size", 12.0, 4, 60, 1,
            Section.DETAILS);
    private static final NumberProperty SPACE = new NumberProperty(key(ID, "space"), "Space between dots", 10.0,
            0, 60, 1, Section.DETAILS);
    private static final double GAP = 18;

    private final NumberReading reading;
    private final MinimalText text;
    private final Limits limits;
    private final MinimalFill fill;
    private final ChoiceProperty align;

    MinimalDotsStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Dots", PanelLook.none());
        this.reading = subject.number();
        this.text = new MinimalText(ID, subject, 60, false);
        this.limits = new Limits(subject);
        this.fill = new MinimalFill(subject);
        this.align = MinimalDrawing.align(ID, subject);
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(text.properties());
        all.addAll(limits.properties());
        all.addAll(fill.properties());
        all.addAll(List.of(align, MinimalDrawing.TRACK, COUNT, DOT_SIZE, SPACE));
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return text.applies(property, input);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        MinimalText.Block block = text.measure(input);
        return new Size(Math.max(block.width, rowWidth(input)), block.height + GAP + input.get(DOT_SIZE));
    }

    private static double rowWidth(StyleInput input) {
        return input.get(COUNT) * (input.get(DOT_SIZE) + input.get(SPACE)) - input.get(SPACE);
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        Size size = contentSize(input);
        double side = input.get(align).equals("Right") ? 1 : 0;
        text.measure(input).draw(g, 0, 0, size.width(), side);

        double fraction = limits.fraction(input, reading.value(input));
        int count = input.get(COUNT).intValue();
        long lit = MinimalDrawing.lit(fraction, count);
        double dot = input.get(DOT_SIZE);
        double x = (size.width() - rowWidth(input)) * side + dot / 2;
        for (int i = 0; i < count; i++) {
            // Smaller when unlit, so the difference also shows on a bright picture.
            MinimalDrawing.dot(g, x + i * (dot + input.get(SPACE)), size.height() - dot / 2,
                    i < lit ? dot : dot * 0.55, i < lit ? fill.of(input, fraction) : input.color(MinimalDrawing.TRACK));
        }
    }
}
