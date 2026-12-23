package com.nikipo.ardupilotoverlay.overlay.style.arc;

import com.nikipo.ardupilotoverlay.overlay.style.BaseStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Icon;
import com.nikipo.ardupilotoverlay.overlay.style.LevelColors;
import com.nikipo.ardupilotoverlay.overlay.style.Limits;
import com.nikipo.ardupilotoverlay.overlay.style.NumberReading;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

/** An open arc of separate cells, for things that run empty. The cells change colour when few are left. */
final class ArcSegmentsStyle extends BaseStyle {

    private static final String ID = "arcSegments";
    private static final NumberProperty THICKNESS =
            new NumberProperty(key(ID, "thickness"), "Arc width", 16.0, 4, 40, 2, Section.DETAILS);
    private static final NumberProperty CELLS =
            new NumberProperty(key(ID, "cells"), "Number of cells", 10.0, 2, 30, 1, Section.DETAILS);
    private static final NumberProperty GAP =
            new NumberProperty(key(ID, "gap"), "Gap between cells", 8.0, 1, 12, 1, Section.DETAILS);
    private static final NumberProperty SWEEP =
            new NumberProperty(key(ID, "sweep"), "Arc length (°)", 240.0, 90, 330, 10, Section.DETAILS);
    private static final FlagProperty ICON = new FlagProperty(key(ID, "icon"), "Icon", true, Section.DETAILS);
    private static final ColorProperty ICON_COLOR =
            new ColorProperty(key(ID, "iconColor"), "Icon", "#ffffffff", Section.COLORS);

    private static final double RADIUS = 104;
    private static final double ICON_SIZE = 36;
    private static final double LABEL_Y = 82;

    private final NumberReading reading;
    private final Icon icon;
    private final Limits limits;
    private final ArcText text;

    ArcSegmentsStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Segmented arc", PanelLook.none());
        this.reading = subject.number();
        this.icon = subject.icon();
        this.limits = new Limits(subject);
        this.text = new ArcText(ID, reading, 60);
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(text.properties());
        all.addAll(limits.properties());
        all.addAll(LevelColors.DEFAULT.properties());
        all.addAll(List.of(ArcDrawing.TRACK, ICON_COLOR, THICKNESS, CELLS, GAP, SWEEP, ICON));
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return property == ICON_COLOR ? input.get(ICON) : text.applies(property, input, false);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        double arcBottom = ArcDrawing.y(RADIUS, input.get(SWEEP) / 2) + 4;
        return new Size(2 * RADIUS, RADIUS + Math.max(LABEL_Y + 8, arcBottom));
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        g.translate(RADIUS, RADIUS);
        double value = reading.value(input);
        double thickness = input.get(THICKNESS);
        paintCells(g, input, RADIUS - thickness / 2, thickness, limits.fraction(input, value));

        // Without a unit below it, the number moves to the middle.
        double middle = text.hasUnitBelow(input) || !input.get(ICON) ? 2 : 10;
        if (input.get(ICON)) {
            icon.draw(g, -ICON_SIZE / 2, middle - text.valueHeight(input) / 2 - 10 - ICON_SIZE, ICON_SIZE,
                    input.color(ICON_COLOR));
        }
        text.paintValue(g, input, 0, middle, ArcText.MIDDLE, 2 * (RADIUS - thickness) - 24);
        text.paintUnit(g, input, 0, 44, ArcText.MIDDLE);
        text.paintLabel(g, input, 0, LABEL_Y, ArcText.MIDDLE, 2 * RADIUS - 60);
    }

    private void paintCells(Graphics2D g, StyleInput input, double radius, double thickness, double fraction) {
        int cells = input.get(CELLS).intValue();
        double sweep = input.get(SWEEP);
        // Many cells on a short arc need smaller gaps.
        double gap = Math.min(Math.toDegrees(input.get(GAP) / radius), 0.6 * sweep / cells);
        double length = (sweep - gap * (cells - 1)) / cells;
        Color color = LevelColors.DEFAULT.of(input, fraction);
        for (int i = 0; i < cells; i++) {
            double from = -sweep / 2 + i * (length + gap);
            // The last cell is only partly full, so small changes are visible as well.
            double full = Math.max(0, Math.min(1, fraction * cells - i));
            if (full < 1) {
                Drawing.arc(g, radius, from + length * full, length * (1 - full), thickness, BasicStroke.CAP_BUTT,
                        input.color(ArcDrawing.TRACK));
            }
            if (full > 0) {
                Drawing.arc(g, radius, from, length * full, thickness, BasicStroke.CAP_BUTT, color);
            }
        }
    }
}
