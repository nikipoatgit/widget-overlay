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
import java.util.ArrayList;
import java.util.List;

/** Label and value beside a stack of blocks that fills upwards when climbing and downwards when sinking. */
final class BroadcastClimbStyle extends BroadcastStyle {

    private static final String ID = "broadcastClimb";
    private static final ColorProperty UP =
            new ColorProperty(key(ID, "up"), "Climbing", Broadcast.LIGHT_BLUE, Section.COLORS);
    private static final ColorProperty DOWN =
            new ColorProperty(key(ID, "down"), "Sinking", "#f6f8fbff", Section.COLORS);
    private static final NumberProperty BLOCKS =
            new NumberProperty(key(ID, "blocks"), "Blocks up and down", 5.0, 1, 12, 1, Section.SCALE);
    private static final NumberProperty BLOCK_WIDTH =
            new NumberProperty(key(ID, "blockWidth"), "Block width", 40.0, 10, 120, 2, Section.DETAILS);
    private static final NumberProperty BLOCK_GAP =
            new NumberProperty(key(ID, "gap"), "Gap between blocks", 3.0, 0, 8, 1, Section.DETAILS);
    private static final NumberProperty HEIGHT =
            new NumberProperty(key(ID, "height"), "Height", 140.0, 80, 500, 10, Section.LAYOUT);
    private static final NumberProperty BAR =
            new NumberProperty(key(ID, "bar"), "Side bar width", 12.0, 0, 80, 2, Section.DETAILS);

    private static final double SPACE = 20;
    private static final double EDGE = 14;
    private static final double ROW_GAP = 18;
    private static final double ZERO = 4;

    private final Limits limits;

    BroadcastClimbStyle(Subject subject) {
        super(ID, "Up and down blocks", subject, Broadcast.PANEL, "#ffffffff", 58, 25);
        limits = new Limits(subject);
    }

    @Override
    protected List<StyleProperty<?>> styleProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(
                List.of(HEIGHT, UP, DOWN, Drawing.TRACK, BLOCKS, BLOCK_WIDTH, BLOCK_GAP, BAR));
        all.addAll(limits.properties());
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return property != accent || input.get(BAR) > 0;
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(input.get(BAR) + textWidth(input) + 3 * SPACE + input.get(BLOCK_WIDTH),
                Broadcast.height(input.get(HEIGHT), textHeight(input)));
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        Size size = contentSize(input);
        double height = size.height();
        double bar = input.get(BAR);
        block(g, input, size.width() - bar, 0, bar, height, input.color(accent));

        double blocksX = SPACE;
        double textX = blocksX + input.get(BLOCK_WIDTH) + SPACE;
        BroadcastFigure figure = figure(input);
        Lettering caption = caption(input);
        double top = (height - textHeight(input)) / 2;
        double width = textWidth(input);
        caption.draw(g, label(input), textX + width - caption.width(label(input)), top + caption.capitalHeight(),
                input.color(labelColor));
        figure.draw(g, textX, top + caption.capitalHeight() + ROW_GAP + figure.font().capitalHeight() / 2, width, 1,
                input.color(textColor()), input.color(textColor()));
        paintBlocks(g, input, blocksX, height / 2);
    }

    private void paintBlocks(Graphics2D g, StyleInput input, double x, double middle) {
        double value = subject.number().value(input);
        double width = input.get(BLOCK_WIDTH);
        int count = input.get(BLOCKS).intValue();
        double pitch = (middle - EDGE - ZERO / 2) / count;
        double blockHeight = Math.max(1, pitch - input.get(BLOCK_GAP));
        for (int side : new int[]{1, -1}) {
            // The limit on this side, reached by the last block.
            double filled = limits.reach(input, value, side > 0) * count;
            for (int i = 0; i < count; i++) {
                double near = middle - side * (ZERO / 2 + input.get(BLOCK_GAP) + i * pitch);
                double part = Math.max(0, Math.min(1, filled - i));
                Broadcast.fill(g, x, Math.min(near, near - side * blockHeight), width, blockHeight,
                        input.color(Drawing.TRACK));
                Broadcast.fill(g, x, Math.min(near, near - side * blockHeight * part), width, blockHeight * part,
                        input.color(side > 0 ? UP : DOWN));
            }
        }
        Broadcast.fill(g, x - 5, middle - ZERO / 2, width + 10, ZERO, input.color(textColor()));
    }

    private double textWidth(StyleInput input) {
        return Math.max(caption(input).width(label(input)), figure(input).width());
    }

    private double textHeight(StyleInput input) {
        return caption(input).capitalHeight() + ROW_GAP + figure(input).font().capitalHeight();
    }
}
