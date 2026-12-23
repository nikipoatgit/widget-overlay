package com.nikipo.ardupilotoverlay.overlay.style.racing;

import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.LevelColors;
import com.nikipo.ardupilotoverlay.overlay.style.Limits;
import com.nikipo.ardupilotoverlay.overlay.style.NumberReading;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/** Slanted cells that empty one after the other: a battery with its terminal, or steps of a rising signal. */
final class RacingCellsStyle extends RacingStyle {

    static final LevelColors COLORS = new LevelColors("#ffffffff", "#ffc933ff", "#ff5148ff");

    private static final double COLUMN_GAP = 20;
    private static final double LABEL_SPACE = 10;
    private static final double TERMINAL_WIDTH = 6;
    private static final double TERMINAL_GAP = 4;
    /** Height of the first step of a signal compared with the last one. */
    private static final double FIRST_STEP = 0.28;

    private final NumberReading reading;
    private final Limits limits;
    private final boolean rising;
    private final NumberProperty length;
    private final NumberProperty height;
    private final NumberProperty cells;
    private final NumberProperty gap;
    private final NumberProperty valueSize;

    /** @param rising whether the cells are steps from low to high, as for a signal, instead of a battery */
    private RacingCellsStyle(StyleCategory category, Subject subject, String id, String name, boolean rising,
                             double length, double height, double cells) {
        super(category, id, name, plate());
        this.reading = subject.number();
        this.limits = new Limits(subject);
        this.rising = rising;
        this.length = new NumberProperty(key(id, "length"), "Length of all cells", length, 40, 600, 10, Section.LAYOUT);
        this.height = new NumberProperty(key(id, "height"), "Cell height", height, 10, 150, 2, Section.LAYOUT);
        this.cells = new NumberProperty(key(id, "cells"), "Number of cells", cells, 2, 20, 1, Section.DETAILS);
        this.gap = new NumberProperty(key(id, "gap"), "Gap between cells", 5.0, 0, 16, 1, Section.DETAILS);
        this.valueSize = new NumberProperty(key(id, "valueSize"), "Value size", 62.0, 20, 160, 2, Section.TEXT);
    }

    static RacingCellsStyle battery(StyleCategory category, Subject subject) {
        return new RacingCellsStyle(category, subject, "racingBattery", "Battery cells", false, 180, 30, 8);
    }

    static RacingCellsStyle signal(StyleCategory category, Subject subject) {
        return new RacingCellsStyle(category, subject, "racingSignal", "Signal steps", true, 90, 62, 5);
    }

    @Override
    protected List<StyleProperty<?>> styleProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(reading.properties());
        all.addAll(limits.properties());
        all.addAll(COLORS.properties());
        all.addAll(List.of(SHOW_LABEL, length, height, Drawing.TEXT, LABEL_COLOR, TRACK, cells, gap, valueSize,
                LABEL_SIZE));
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return property != reading.label() && property != LABEL_SIZE && property != LABEL_COLOR
                || input.get(SHOW_LABEL);
    }

    @Override
    Size uprightSize(StyleInput input) {
        RacingNumber number = number(input);
        double textColumn = rising ? Math.max(number.width(), labelWidth(input)) : number.width();
        return new Size(cellsWidth(input) + COLUMN_GAP + textColumn, Math.max(
                rising ? input.get(height) : labelHeight(input) + input.get(height),
                rising ? labelHeight(input) + number.height() : number.height()));
    }

    /** A battery has its label above the cells, a signal above the number, because its cells are narrow and high. */
    @Override
    void paintUpright(Graphics2D g, StyleInput input) {
        Size size = uprightSize(input);
        double textX = cellsWidth(input) + COLUMN_GAP;
        paintCells(g, input, size.height());
        if (rising) {
            number(input).draw(g, textX, size.height(), input.color(Drawing.TEXT));
        } else {
            number(input).drawRight(g, size.width(), size.height(), input.color(Drawing.TEXT));
        }
        if (input.get(SHOW_LABEL)) {
            Lettering font = labelFont(input);
            double top = size.height() - labelHeight(input) - (rising ? number(input).height() : input.get(height));
            font.draw(g, input.get(reading.label()), rising ? textX : 0, top + font.capitalHeight(),
                    input.color(LABEL_COLOR));
        }
    }

    private void paintCells(Graphics2D g, StyleInput input, double bottom) {
        double value = reading.value(input);
        double fraction = limits.fraction(input, value);
        Color empty = input.color(TRACK);
        Color full = COLORS.of(input, fraction);
        int count = input.get(cells).intValue();
        double step = (input.get(length) + input.get(gap)) / count;
        double cellWidth = Math.max(1, step - input.get(gap));
        for (int i = 0; i < count; i++) {
            double part = rising ? FIRST_STEP + (1 - FIRST_STEP) * i / (count - 1) : 1;
            double cellHeight = input.get(height) * part;
            g.setColor(Drawing.mix(empty, full, fraction * count - i));
            g.fill(new Rectangle2D.Double(i * step, bottom - cellHeight, cellWidth, cellHeight));
        }
        if (!rising) {
            g.setColor(Double.isFinite(value) && fraction == 1 ? full : empty);
            g.fill(new Rectangle2D.Double(input.get(length) + TERMINAL_GAP, bottom - input.get(height) * 0.72,
                    TERMINAL_WIDTH, input.get(height) * 0.44));
        }
    }

    private double cellsWidth(StyleInput input) {
        return input.get(length) + (rising ? 0 : TERMINAL_GAP + TERMINAL_WIDTH);
    }

    private RacingNumber number(StyleInput input) {
        return RacingNumber.of(reading, limits, input, input.get(valueSize));
    }

    private Lettering labelFont(StyleInput input) {
        return labelFont(input, input.get(reading.label()), rising ? Double.MAX_VALUE : cellsWidth(input));
    }

    private double labelWidth(StyleInput input) {
        return input.get(SHOW_LABEL) ? labelFont(input).width(input.get(reading.label())) : 0;
    }

    private double labelHeight(StyleInput input) {
        return input.get(SHOW_LABEL) ? labelFont(input).capitalHeight() + LABEL_SPACE : 0;
    }
}
