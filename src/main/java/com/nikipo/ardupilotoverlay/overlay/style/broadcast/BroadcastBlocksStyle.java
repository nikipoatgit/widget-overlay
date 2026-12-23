package com.nikipo.ardupilotoverlay.overlay.style.broadcast;

import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.LevelColors;
import com.nikipo.ardupilotoverlay.overlay.style.Limits;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ChoiceProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

/** A row of blocks that empties like a battery, or a staircase of them for a signal, beside a large number. */
final class BroadcastBlocksStyle extends BroadcastStyle {

    private static final String ID = "broadcastBlocks";
    private static final NumberProperty COUNT =
            new NumberProperty(key(ID, "count"), "Number of blocks", 10.0, 2, 40, 1, Section.SCALE);
    private static final NumberProperty LENGTH =
            new NumberProperty(key(ID, "length"), "Length of the row", 210.0, 80, 1000, 10, Section.LAYOUT);
    private static final NumberProperty BLOCK_HEIGHT =
            new NumberProperty(key(ID, "blockHeight"), "Block height", 32.0, 6, 120, 2, Section.LAYOUT);
    private static final NumberProperty GAP =
            new NumberProperty(key(ID, "gap"), "Gap between blocks", 4.0, 0, 20, 1, Section.DETAILS);
    private static final NumberProperty BAR =
            new NumberProperty(key(ID, "bar"), "Side bar width", 12.0, 0, 80, 2, Section.DETAILS);
    private static final double SPACE = 20;
    private static final double ROW_GAP = 13;
    private static final double LOWEST_STEP = 0.15;

    private final Limits limits;
    private final ChoiceProperty shape;
    private final ChoiceProperty barColor;

    BroadcastBlocksStyle(Subject subject) {
        super(ID, "Block meter", subject, Broadcast.PANEL, "#ffffffff", 56, 25);
        limits = new Limits(subject);
        shape = new ChoiceProperty(key(ID, "shape"), "Blocks",
                subject.kind() == Subject.Kind.SIGNAL ? "Rising" : "Level", List.of("Level", "Rising"),
                Section.DETAILS);
        barColor = new ChoiceProperty(key(ID, "barColor"), "Side bar colour", "Accent",
                List.of("Accent", "Same as blocks"), Section.COLORS);
    }

    @Override
    protected List<StyleProperty<?>> styleProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(
                List.of(LENGTH, BLOCK_HEIGHT, Drawing.TRACK, barColor, COUNT, GAP, shape, BAR));
        all.addAll(limits.properties());
        all.addAll(LevelColors.DEFAULT.properties());
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        if (property == accent) {
            return input.get(BAR) > 0 && input.get(barColor).equals("Accent");
        }
        return property != barColor || input.get(BAR) > 0;
    }

    @Override
    protected Size contentSize(StyleInput input) {
        BroadcastFigure figure = figure(input);
        double rows = caption(input).capitalHeight() + ROW_GAP + input.get(BLOCK_HEIGHT);
        return new Size(input.get(BAR) + input.get(LENGTH) + figure.width() + 3 * SPACE,
                Math.max(rows, figure.font().capitalHeight()) + 2 * SPACE);
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        Size size = contentSize(input);
        double value = subject.number().value(input);
        double fraction = limits.fraction(input, value);
        Color level = LevelColors.DEFAULT.of(input, fraction);
        boolean sameColor = input.get(barColor).equals("Same as blocks") && Double.isFinite(value);
        double bar = input.get(BAR);
        boolean right = subject.right();
        block(g, input, right ? size.width() - bar : 0, 0, bar, size.height(), sameColor ? level : input.color(accent));

        double length = input.get(LENGTH);
        double figureWidth = figure(input).width();
        double blocksX = right ? SPACE : bar + SPACE;
        double top = (size.height() - caption(input).capitalHeight() - ROW_GAP - input.get(BLOCK_HEIGHT)) / 2;
        double labelBase = top + caption(input).capitalHeight();
        Lettering caption = caption(input).fitting(label(input), length);
        caption.draw(g, label(input), blocksX, labelBase, input.color(labelColor));
        paintBlocks(g, input, blocksX, labelBase + ROW_GAP, Double.isFinite(value) ? fraction : 0, level);
        figure(input).draw(g, blocksX + length + SPACE, size.height() / 2, figureWidth, 1,
                input.color(textColor()), input.color(textColor()));
    }

    private void paintBlocks(Graphics2D g, StyleInput input, double left, double top, double fraction, Color color) {
        int count = input.get(COUNT).intValue();
        double full = input.get(BLOCK_HEIGHT);
        double pitch = (input.get(LENGTH) + input.get(GAP)) / count;
        double width = Math.max(1, pitch - input.get(GAP));
        for (int i = 0; i < count; i++) {
            double height = input.get(shape).equals("Rising")
                    ? full * (LOWEST_STEP + (1 - LOWEST_STEP) * i / (count - 1)) : full;
            double x = left + i * pitch;
            // The last lit block is lit in part, so small changes show as well.
            double part = Math.max(0, Math.min(1, fraction * count - i));
            Broadcast.fill(g, x, top + full - height, width, height, input.color(Drawing.TRACK));
            Broadcast.fill(g, x, top + full - height, width * part, height, color);
        }
    }
}
