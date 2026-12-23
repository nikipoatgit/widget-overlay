package com.nikipo.ardupilotoverlay.overlay.style.classic;

import com.nikipo.ardupilotoverlay.overlay.style.BaseStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.PositionReading;
import com.nikipo.ardupilotoverlay.overlay.style.Reading;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

/** A mechanical counter: every digit in a cell of its own, in one row or in two rows for a position. */
final class ClassicCounterStyle extends BaseStyle {

    private static final String ID = "classicCounter";
    private static final ColorProperty CELL = new ColorProperty(key(ID, "cell"), "Cells", "#000000a6", Section.COLORS);
    private static final NumberProperty GAP =
            new NumberProperty(key(ID, "gap"), "Gap between cells", 3.0, 0, 16, 1, Section.DETAILS);
    private static final double ROW_GAP = 8;
    private static final double LABEL_GAP = 11;
    private static final ClassicInk INK = ClassicInk.DARK;

    private final Reading reading;
    private final PositionReading position;
    private final NumberProperty cells;
    private final NumberProperty valueSize;

    ClassicCounterStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Counter", PanelLook.box(ClassicInk.FACE, 12, 12));
        this.reading = subject.reading();
        this.position = subject.kind() == Subject.Kind.POSITION ? subject.position() : null;
        this.cells = new NumberProperty(key(ID, "cells"), "Fewest cells", position == null ? 4.0 : 10, 1, 14, 1,
                Section.DETAILS);
        this.valueSize = new NumberProperty(key(ID, "valueSize"), "Digit size", position == null ? 44.0 : 30, 16, 100,
                2, Section.TEXT);
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(reading.properties());
        all.addAll(List.of(ClassicParts.SHOW_LABEL, INK.text(), INK.label(), CELL, ClassicParts.FONT, valueSize,
                ClassicParts.LABEL_SIZE, cells, GAP));
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return property != reading.label() || input.get(ClassicParts.SHOW_LABEL);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        double width = 0;
        for (String[] row : rows(input)) {
            width = Math.max(width, rowWidth(input, row));
        }
        double height = labelHeight(input) + rows(input).size() * (cellHeight(input) + ROW_GAP) - ROW_GAP;
        return new Size(Math.max(width, labelHeight(input) > 0 ? labelFont(input).width(label(input)) : 0), height);
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        double y = labelHeight(input);
        if (y > 0) {
            labelFont(input).draw(g, label(input), 1, y - LABEL_GAP, input.color(INK.label()));
        }
        for (String[] row : rows(input)) {
            paintRow(g, input, row, y);
            y += cellHeight(input) + ROW_GAP;
        }
    }

    private void paintRow(Graphics2D widget, StyleInput input, String[] row, double y) {
        Graphics2D g = Drawing.unflipped(widget, 0, rowWidth(input, row));
        Lettering font = font(input);
        double height = cellHeight(input);
        double x = 0;
        for (char character : row[0].toCharArray()) {
            double width = cellWidth(font, character);
            ClassicParts.window(g, x + width / 2, y + height / 2, width, height, input.color(CELL));
            font.drawCentered(g, String.valueOf(character), x + width / 2, y + height / 2, input.color(INK.text()));
            x += width + input.get(GAP);
        }
        labelFont(input).draw(g, row[1], x + 7, y + (height + font.capitalHeight()) / 2, input.color(INK.label()));
        g.dispose();
    }

    private double rowWidth(StyleInput input, String[] row) {
        Lettering font = font(input);
        double width = 0;
        for (char character : row[0].toCharArray()) {
            width += cellWidth(font, character) + input.get(GAP);
        }
        return row[1].isEmpty() ? width - input.get(GAP) : width + 7 + labelFont(input).width(row[1]);
    }

    /** The point gets a narrow cell, everything else one of the same width. */
    private static double cellWidth(Lettering font, char character) {
        return font.width("0") * (character == '.' ? 0.75 : 1.45);
    }

    /** For each row the text of the cells and the unit behind them. */
    private List<String[]> rows(StyleInput input) {
        if (position == null) {
            return List.<String[]>of(new String[]{padded(input, reading.text(input)), reading.unit(input)});
        }
        return List.of(coordinate(input, position.latitude(input)), coordinate(input, position.longitude(input)));
    }

    /** Moves the letter of the direction out of the cells. */
    private String[] coordinate(StyleInput input, String text) {
        int space = text.indexOf(' ');
        return space < 0 ? new String[]{padded(input, text), ""}
                : new String[]{padded(input, text.substring(0, space).replace("°", text.contains("'") ? "°" : "")),
                        text.substring(space + 1)};
    }

    /** Empty cells in front keep the width the same while the number grows. */
    private String padded(StyleInput input, String text) {
        return " ".repeat(Math.max(0, input.get(cells).intValue() - text.length())) + text;
    }

    private Lettering font(StyleInput input) {
        return Lettering.of(input.get(ClassicParts.FONT), input.get(valueSize));
    }

    private Lettering labelFont(StyleInput input) {
        return ClassicParts.captionFont(input, label(input), Double.MAX_VALUE);
    }

    private String label(StyleInput input) {
        return input.get(reading.label());
    }

    private double cellHeight(StyleInput input) {
        return input.get(valueSize) * 1.2;
    }

    /** With the gap below it, or 0 without a label. */
    private double labelHeight(StyleInput input) {
        return input.get(ClassicParts.SHOW_LABEL) && !label(input).isEmpty()
                ? labelFont(input).capitalHeight() + LABEL_GAP : 0;
    }
}
