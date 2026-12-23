package com.nikipo.ardupilotoverlay.overlay.style.broadcast;

import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.Limits;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

/** Stacked rows like a timing tower: the numbers scroll past a solid block with the present value. */
final class BroadcastTowerStyle extends BroadcastStyle {

    private static final String ID = "broadcastTower";
    private static final NumberProperty WIDTH =
            new NumberProperty(key(ID, "width"), "Least width", 190.0, 100, 600, 10, Section.LAYOUT);
    private static final NumberProperty ROWS =
            new NumberProperty(key(ID, "rows"), "Rows above and below", 3.0, 1, 8, 1, Section.SCALE);
    private static final NumberProperty ROW_HEIGHT =
            new NumberProperty(key(ID, "rowHeight"), "Row height", 40.0, 24, 100, 2, Section.LAYOUT);
    private static final NumberProperty NUMBER_SIZE =
            new NumberProperty(key(ID, "numberSize"), "Row number size", 28.0, 14, 80, 1, Section.TEXT);
    private static final ColorProperty NUMBERS =
            new ColorProperty(key(ID, "numbers"), "Row numbers", Broadcast.GREY_TEXT, Section.COLORS);
    private static final ColorProperty LINES =
            new ColorProperty(key(ID, "lines"), "Lines between rows", "#ffffff40", Section.COLORS);
    private static final ColorProperty HEADER =
            new ColorProperty(key(ID, "header"), "Header", "#f6f8fbff", Section.COLORS);

    private static final double SPACE = 18;
    private static final double HEADER_HEIGHT = 40;

    private final NumberProperty step;

    BroadcastTowerStyle(Subject subject) {
        super(ID, "Timing tower", subject, Broadcast.PANEL, "#0e131bff", 50, 25);
        step = new NumberProperty(key(ID, "step"), "Number every", subject.step() / 2, 0.1, 10_000, 1, Section.SCALE,
                subject.number().usualUnit());
    }

    /** Both sides look the same. */
    @Override
    protected boolean canFlip() {
        return false;
    }

    @Override
    protected List<StyleProperty<?>> styleProperties() {
        return List.of(WIDTH, ROW_HEIGHT, HEADER, NUMBERS, LINES, NUMBER_SIZE, step, ROWS);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        double text = Math.max(figure(input).width(), caption(input).width(label(input)));
        return new Size(Math.max(input.get(WIDTH), text + 2 * SPACE),
                headerHeight(input) + 2 * wing(input) + blockHeight(input));
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        Size size = contentSize(input);
        double width = size.width();
        double blockHeight = blockHeight(input);
        double middle = headerHeight(input) + wing(input) + blockHeight / 2;
        paintRows(g, input, width, middle);

        block(g, input, 0, 0, width, headerHeight(input), input.color(HEADER));
        caption(input).drawCentered(g, label(input), width / 2, headerHeight(input) / 2, input.color(labelColor));
        block(g, input, 0, middle - blockHeight / 2, width, blockHeight, input.color(accent));
        figure(input).draw(g, SPACE, middle, width - 2 * SPACE, 0.5,
                input.color(textColor()), input.color(textColor()));
    }

    private void paintRows(Graphics2D g, StyleInput input, double width, double middle) {
        double value = subject.number().value(input);
        if (!Double.isFinite(value)) {
            return;
        }
        double distance = input.get(step);
        double rowHeight = input.get(ROW_HEIGHT);
        double reach = wing(input) + blockHeight(input) / 2;
        Lettering font = Lettering.of(input.get(this.font), input.get(NUMBER_SIZE));
        Graphics2D rows = (Graphics2D) g.create();
        rows.clip(new Rectangle2D.Double(0, middle - reach, width, 2 * reach));
        long first = (long) Math.floor(value / distance - reach / rowHeight);
        long last = (long) Math.ceil(value / distance + reach / rowHeight);
        for (long i = first; i <= last; i++) {
            double y = middle + (value / distance - i) * rowHeight;
            // Everything fades before it would be cut off by the ends or by the block.
            double line = y - rowHeight / 2;
            Broadcast.fill(rows, SPACE, line - 1, width - 2 * SPACE, 2,
                    Drawing.faded(input.color(LINES), visible(input, line - middle, 2)));
            // Speeds have no numbers below zero, but the empty rows still show the end of the scale.
            if (i < 0 && value >= 0) {
                continue;
            }
            font.drawCentered(rows, Limits.number(i * distance), width / 2, y,
                    Drawing.faded(input.color(NUMBERS), visible(input, y - middle, font.capitalHeight() / 2)));
        }
        rows.dispose();
    }

    /** From 0 to 1, how much of something is seen at a distance from the middle. */
    private double visible(StyleInput input, double distance, double halfHeight) {
        double inner = Math.abs(distance) - blockHeight(input) / 2;
        double outer = wing(input) - inner;
        return Math.max(0, Math.min(1, (Math.min(inner, outer) - halfHeight) / 8));
    }

    /** Height of the rows on one side of the block. */
    private static double wing(StyleInput input) {
        return input.get(ROWS) * input.get(ROW_HEIGHT);
    }

    private double blockHeight(StyleInput input) {
        return figure(input).font().capitalHeight() + 32;
    }

    private double headerHeight(StyleInput input) {
        return Broadcast.height(HEADER_HEIGHT, caption(input).capitalHeight());
    }
}
