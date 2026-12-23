package com.nikipo.ardupilotoverlay.overlay.style.arc;

import com.nikipo.ardupilotoverlay.overlay.style.BaseStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ChoiceProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

/** Label and value between two shallow arcs that hold them like brackets. */
final class ArcBracketStyle extends BaseStyle {

    private static final String ID = "arcBracket";
    private static final ChoiceProperty SIDES =
            new ChoiceProperty(key(ID, "sides"), "Arcs", "Both", List.of("Both", "Left", "Right"), Section.DETAILS);
    private static final NumberProperty THICKNESS =
            new NumberProperty(key(ID, "thickness"), "Arc width", 6.0, 2, 20, 1, Section.DETAILS);
    private static final NumberProperty BEND =
            new NumberProperty(key(ID, "bend"), "Bend of the arcs (°)", 80.0, 20, 170, 10, Section.DETAILS);
    private static final NumberProperty GAP =
            new NumberProperty(key(ID, "gap"), "Gap to the text", 14.0, 0, 80, 2, Section.LAYOUT);

    private static final double ROW_GAP = 14;
    private static final double OVERHANG = 14;

    private final ArcText text;
    private final ArcStateColor color;

    ArcBracketStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Brackets", PanelLook.none());
        this.text = new ArcText(ID, subject.reading(), subject.kind() == Subject.Kind.POSITION ? 36 : 52);
        this.color = new ArcStateColor(subject.reading());
    }

    /** Both sides look the same. */
    @Override
    protected boolean canFlip() {
        return false;
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(text.properties());
        all.addAll(color.properties());
        all.addAll(List.of(SIDES, THICKNESS, BEND, GAP));
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return text.applies(property, input, false);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        double sides = input.get(SIDES).equals("Both") ? 2 : 1;
        return new Size(textWidth(input) + sides * (depth(input) + input.get(GAP)), height(input));
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        String sides = input.get(SIDES);
        Size size = contentSize(input);
        double thickness = input.get(THICKNESS);
        double bend = input.get(BEND);
        double radius = radius(input);
        if (!sides.equals("Right")) {
            paintArc(g, input, radius + thickness / 2, -90 - bend / 2);
        }
        if (!sides.equals("Left")) {
            paintArc(g, input, size.width() - radius - thickness / 2, 90 - bend / 2);
        }

        double left = sides.equals("Right") ? 0 : depth(input) + input.get(GAP);
        double middle = left + textWidth(input) / 2;
        double labelHeight = text.labelHeight(input);
        text.paintLabel(g, input, middle, OVERHANG + labelHeight / 2, ArcText.MIDDLE, Double.MAX_VALUE);
        text.paintLine(g, input, middle - text.lineWidth(input) / 2,
                size.height() - OVERHANG - text.valueHeight(input) / 2);
    }

    private void paintArc(Graphics2D g, StyleInput input, double centerX, double from) {
        Graphics2D arc = (Graphics2D) g.create();
        arc.translate(centerX, height(input) / 2);
        Drawing.arc(arc, radius(input), from, input.get(BEND), input.get(THICKNESS), BasicStroke.CAP_ROUND,
                color.of(input));
        arc.dispose();
    }

    private double textWidth(StyleInput input) {
        return Math.max(text.lineWidth(input), text.labelWidth(input));
    }

    private double height(StyleInput input) {
        double label = text.labelHeight(input);
        return 2 * OVERHANG + text.valueHeight(input) + (label > 0 ? label + ROW_GAP : 0);
    }

    private double radius(StyleInput input) {
        return (height(input) - input.get(THICKNESS)) / 2 / Math.sin(Math.toRadians(input.get(BEND) / 2));
    }

    private double depth(StyleInput input) {
        return radius(input) * (1 - Math.cos(Math.toRadians(input.get(BEND) / 2))) + input.get(THICKNESS);
    }
}
