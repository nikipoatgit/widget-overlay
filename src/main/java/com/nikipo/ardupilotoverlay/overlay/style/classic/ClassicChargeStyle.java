package com.nikipo.ardupilotoverlay.overlay.style.classic;

import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.TextProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

/** A fuel gauge for the battery: a short fan from empty to full with coloured ranges. */
final class ClassicChargeStyle extends ClassicGaugeStyle {

    private static final String ID = "classicCharge";
    private static final TextProperty EMPTY =
            new TextProperty(key(ID, "empty"), "Mark for empty", "E", Section.CONTENT);
    private static final TextProperty FULL = new TextProperty(key(ID, "full"), "Mark for full", "F", Section.CONTENT);
    private static final NumberProperty DIVISIONS =
            new NumberProperty(key(ID, "divisions"), "Scale divisions", 4.0, 1, 12, 1, Section.SCALE);
    private static final NumberProperty MARK_SIZE =
            new NumberProperty(key(ID, "markSize"), "Mark size", 24.0, 12, 40, 1, Section.TEXT);

    private static final double RADIUS = 96;
    /** The needle turns below the middle of the face, so the fan can be wide. */
    private static final double HUB_Y = 18;
    private static final double FAN = 104;
    private static final double SPREAD = 54;

    private final ClassicRanges ranges = ClassicRanges.low();

    ClassicChargeStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Fuel gauge", subject, ClassicInk.DARK, 36, PanelLook.disc(ClassicInk.FACE, 8));
    }

    @Override
    List<StyleProperty<?>> dialProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(List.of(EMPTY, FULL, ink.scale()));
        all.addAll(limits.properties());
        all.addAll(ranges.properties());
        all.addAll(List.of(DIVISIONS, MARK_SIZE));
        return all;
    }

    @Override
    boolean dialApplies(StyleProperty<?> property, StyleInput input) {
        return ranges.applies(property, input);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(2 * RADIUS, 2 * RADIUS);
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        g.translate(RADIUS, RADIUS + HUB_Y);
        ranges.paint(g, input, FAN, -SPREAD, 2 * SPREAD);
        Color color = input.color(ink.scale());
        double outer = FAN - ranges.width(input) - 4;
        int divisions = input.get(DIVISIONS).intValue();
        for (int i = 0; i <= divisions; i++) {
            boolean end = i == 0 || i == divisions;
            Drawing.tick(g, -SPREAD + 2 * SPREAD * i / divisions, outer, outer - (end ? 16 : 10), end ? 4 : 3, color);
        }
        paintMark(g, input, input.get(EMPTY), -1);
        paintMark(g, input, input.get(FULL), 1);
        paintValue(g, input, 0, 33, 0, 100);
        paintLabel(g, input, 0, 63, 0, 84);
        paintNeedle(g, input, -SPREAD, 2 * SPREAD, outer - 6);
    }

    /** Below the end of the fan. */
    private void paintMark(Graphics2D g, StyleInput input, String text, int side) {
        ClassicParts.fitted(input, input.get(MARK_SIZE), text, 40)
                .drawCentered(g, text, side * 60, -14, input.color(ink.scale()));
    }
}
