package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.style.Drawing;
import com.nikipo.widgetoverlay.overlay.style.Lettering;
import com.nikipo.widgetoverlay.overlay.style.PositionReading;
import com.nikipo.widgetoverlay.overlay.style.Reading;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;
import com.nikipo.widgetoverlay.overlay.widget.WidgetStyle.Size;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;
import java.util.function.ToIntFunction;

/**
 * The value with every character in a cell of its own, for counters and split-flap boards. "fewest" adds empty cells
 * in front, so the width stays the same while the number grows. "unit" describes the small text behind the cells.
 * For a position, "show" chooses the latitude or the longitude, whose letter then stands in place of the unit.
 */
final class CharacterCellsPart implements Part {

    private static final int MOST = 50;
    /** Widths compared to a digit. */
    private static final double CELL = 1.45;
    private static final double POINT_CELL = 0.75;

    private enum Content {
        VALUE, LATITUDE, LONGITUDE
    }

    /** @param gap in addition to the one between the cells */
    private record Unit(Typeface typeface, ToDoubleFunction<StyleInput> size, double gap,
                        Function<StyleInput, Color> color) {

        static Unit read(Fields fields) {
            return new Unit(Typeface.read(fields), fields.numberFrom(1, "size"), fields.constant("gap"),
                    fields.color("color"));
        }
    }

    /** What stands in the cells and behind them. */
    private record Row(String cells, String unit) {
    }

    private final Function<StyleInput, Row> row;
    private final Typeface typeface;
    private final ToDoubleFunction<StyleInput> size;
    private final Function<StyleInput, Color> color;
    private final ToIntFunction<StyleInput> fewest;
    private final ToDoubleFunction<StyleInput> height;
    private final ToDoubleFunction<StyleInput> gap;
    private final double corners;
    private final Function<StyleInput, Color> cell;
    private final Unit unit;

    CharacterCellsPart(Fields fields) {
        row = row(fields, fields.has("show") ? fields.word("show", Content.class) : Content.VALUE);
        typeface = Typeface.read(fields);
        size = fields.numberFrom(1, "size");
        color = fields.color("color");
        fewest = fields.count("fewest", MOST);
        height = fields.number("height");
        gap = fields.number("cellGap");
        corners = fields.has("corners") ? fields.constant("corners") : 0;
        cell = fields.color("cell");
        unit = fields.object("unit", Unit::read);
    }

    private static Function<StyleInput, Row> row(Fields fields, Content content) {
        Reading reading = fields.reading();
        if (content == Content.VALUE) {
            return input -> new Row(reading.text(input), reading.unit(input));
        }
        if (!(reading instanceof PositionReading position)) {
            throw fields.error("show", "needs a position, which " + fields.kind() + " is not");
        }
        return input -> coordinate(content == Content.LATITUDE ? position.latitude(input) : position.longitude(input));
    }

    /** Moves the letter of the direction out of the cells. */
    private static Row coordinate(String text) {
        int space = text.indexOf(' ');
        return space < 0 ? new Row(text, "")
                : new Row(text.substring(0, space).replace("°", text.contains("'") ? "°" : ""),
                        text.substring(space + 1));
    }

    private Row padded(StyleInput input) {
        Row plain = row.apply(input);
        return new Row(" ".repeat(Math.max(0, fewest.applyAsInt(input) - plain.cells.length())) + plain.cells,
                plain.unit);
    }

    /** The point gets a narrow cell, everything else one of the same width. */
    private static double cellWidth(Lettering font, char character) {
        return font.width("0") * (character == '.' ? POINT_CELL : CELL);
    }

    private Lettering font(StyleInput input) {
        return typeface.of(input, size.applyAsDouble(input));
    }

    private Lettering unitFont(StyleInput input) {
        return unit.typeface.of(input, unit.size.applyAsDouble(input));
    }

    @Override
    public Size size(StyleInput input) {
        Row shown = padded(input);
        Lettering font = font(input);
        double between = gap.applyAsDouble(input);
        double width = 0;
        for (char character : shown.cells.toCharArray()) {
            width += cellWidth(font, character) + between;
        }
        return new Size(shown.unit.isEmpty() ? width - between
                : width + unit.gap + unitFont(input).width(shown.unit), height.applyAsDouble(input));
    }

    @Override
    public void paint(Graphics2D widget, StyleInput input) {
        Size whole = size(input);
        Graphics2D g = Drawing.unflipped(widget, 0, whole.width());
        Row shown = padded(input);
        Lettering font = font(input);
        double x = 0;
        for (char character : shown.cells.toCharArray()) {
            double width = cellWidth(font, character);
            g.setColor(cell.apply(input));
            g.fill(new RoundRectangle2D.Double(x, 0, width, whole.height(), 2 * corners, 2 * corners));
            font.drawCentered(g, String.valueOf(character), x + width / 2, whole.height() / 2, color.apply(input));
            x += width + gap.applyAsDouble(input);
        }
        unitFont(input).draw(g, shown.unit, x + unit.gap, (whole.height() + font.capitalHeight()) / 2,
                unit.color.apply(input));
        g.dispose();
    }
}
