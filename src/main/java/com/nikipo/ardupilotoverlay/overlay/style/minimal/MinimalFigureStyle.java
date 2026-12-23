package com.nikipo.ardupilotoverlay.overlay.style.minimal;

import com.nikipo.ardupilotoverlay.overlay.style.BaseStyle;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ChoiceProperty;

import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

/** One very large number with a small raised unit, below a short coloured line. */
final class MinimalFigureStyle extends BaseStyle {

    private static final String ID = "minimalFigure";

    private final MinimalText text;
    private final MinimalRule rule = new MinimalRule(ID);
    private final ChoiceProperty align;

    MinimalFigureStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Large number", PanelLook.none());
        // Coordinates have many digits.
        boolean isLong = subject.number().decimals().defaultValue() > 3;
        this.text = new MinimalText(ID, subject, isLong ? 48 : 84, true);
        this.align = MinimalDrawing.align(ID, subject);
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(text.properties());
        all.add(align);
        all.addAll(rule.properties());
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return text.applies(property, input) && rule.applies(property, input);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        MinimalText.Block block = text.measure(input);
        return new Size(Math.max(block.width, rule.width(input)), rule.height(input) + block.height);
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        double width = contentSize(input).width();
        double side = input.get(align).equals("Right") ? 1 : 0;
        rule.draw(g, input, width, side);
        text.measure(input).draw(g, 0, rule.height(input), width, side);
    }
}
