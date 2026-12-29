package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.style.Drawing;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;
import com.nikipo.widgetoverlay.overlay.widget.WidgetStyle.Size;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Line2D;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import java.util.function.ToIntFunction;

/**
 * A row of cells that light up to the value, from the left, or from the bottom if it is "upright". With "downwards"
 * an upright one starts at the top, for values below zero.
 */
final class SegmentsPart extends SizedPart {

    private static final int MOST = 200;

    /** What happens to the cell in which the value lies. */
    private enum Last {
        /** Its colour is mixed. */
        MIXED,
        /** It is filled in part. */
        CUT,
        /** It is lit like the others as soon as the value reaches its middle. */
        WHOLE,
        /** It is lit like the others as soon as the value goes beyond its start. */
        REACHED,
        /** Cells are dots that grow to round bars. This one has grown in part, and its colour is mixed. */
        GROWN
    }

    /** Lit cells get more solid towards the value. @param from opacity at the start of the row */
    private record Fade(Predicate<StyleInput> when, double from) {

        static Fade read(Fields fields) {
            return new Fade(fields.condition("when"), fields.opacity("from"));
        }

        Color of(StyleInput input, Color color, int cell, double lit) {
            return when.test(input)
                    ? Drawing.faded(color, from + (1 - from) * Math.min(1, (cell + 1) / Math.max(1, lit))) : color;
        }
    }

    /** How large cells are that are not lit, compared to lit ones. Smaller ones also stand out on bright pictures. */
    private record Unlit(double length, double height) {

        static final Unlit LIKE_LIT = new Unlit(1, 1);

        static Unlit read(Fields fields) {
            return new Unlit(fields.has("length") ? fields.opacity("length") : 1,
                    fields.has("height") ? fields.opacity("height") : 1);
        }
    }

    private final ValueRange range;
    private final boolean upright;
    private final boolean downwards;
    private final ToIntFunction<StyleInput> count;
    private final ToDoubleFunction<StyleInput> gap;
    private final ToDoubleFunction<StyleInput> cellShare;
    private final boolean gapBefore;
    private final ToDoubleFunction<StyleInput> fixedCell;
    private final double mostShare;
    private final Unlit unlit;
    private final int leastLit;
    private final double first;
    private final Predicate<StyleInput> rising;
    private final Growth growth;
    private final LimitZone zone;
    private final Fade fade;
    private final ToDoubleFunction<StyleInput> corners;
    private final boolean flatten;
    private final Last last;
    private final Function<StyleInput, Color> color;
    private final Function<StyleInput, Color> track;

    SegmentsPart(Fields fields) {
        super(fields);
        range = ValueRange.read(fields);
        upright = fields.has("upright") && fields.flag("upright");
        downwards = fields.has("downwards") && fields.flag("downwards");
        count = fields.count("count", MOST);
        // Either the gap itself, or how much of the distance from cell to cell is filled, from 0 to 1.
        cellShare = fields.has("cellShare") ? fields.number("cellShare") : null;
        // Or the length of a cell. The row is then as long as its cells and gaps, or spreads them over its width.
        fixedCell = fields.has("cell") ? fields.numberFrom(0, "cell") : null;
        // Such cells are never a larger part of the row than this.
        mostShare = fields.has("mostShare") ? fields.opacity("mostShare") : 1;
        gap = cellShare != null || fixedCell != null && !fields.has("gap") ? null : fields.number("gap");
        // Whether there is a gap before the first cell too. Only together with "cellShare".
        gapBefore = cellShare != null && fields.has("gapBefore") && fields.flag("gapBefore");
        unlit = fields.has("unlit") ? fields.object("unlit", Unlit::read) : Unlit.LIKE_LIT;
        // Cells that are lit by any value above the start of the scale. Only for whole cells.
        leastLit = fields.has("leastLit") ? (int) fields.constant("leastLit") : 0;
        // Height of the first cell compared to the last one, for rows that rise.
        first = fields.has("first") ? fields.opacity("first") : 1;
        rising = fields.condition("rising");
        growth = fields.has("growth") ? fields.word("growth", Growth.class) : Growth.TO_LAST;
        zone = fields.has("zone") ? fields.object("zone", LimitZone::read) : null;
        fade = fields.has("fade") ? fields.object("fade", Fade::read) : null;
        corners = fields.numberOr("corners", 0);
        // Corners of cells that are thinner than they are get flat instead of small.
        flatten = fields.has("flatten") && fields.flag("flatten");
        last = fields.word("last", Last.class);
        color = fields.color("color");
        track = fields.color("track");
    }

    @Override
    public Size size(StyleInput input, Size room) {
        Size size = super.size(input, room);
        if (fixedCell == null || gap == null) {
            return size;
        }
        double space = gap.applyAsDouble(input);
        double length = count.applyAsInt(input) * (fixedCell.applyAsDouble(input) + space) - space;
        return upright ? new Size(size.width(), length) : new Size(length, size.height());
    }

    @Override
    void paintArea(Graphics2D g, StyleInput input, Size size) {
        int cells = count.applyAsInt(input);
        double length = upright ? size.height() : size.width();
        double pitch;
        double cell;
        if (fixedCell != null) {
            cell = Math.min(fixedCell.applyAsDouble(input), length / cells * mostShare);
            pitch = cells == 1 ? 0 : (length - cell) / (cells - 1);
        } else if (cellShare != null) {
            pitch = gapBefore ? length / cells : length / (cells - 1 + cellShare.applyAsDouble(input));
            cell = pitch * cellShare.applyAsDouble(input);
        } else {
            pitch = (length + gap.applyAsDouble(input)) / cells;
            cell = Math.max(1, pitch - gap.applyAsDouble(input));
        }
        double low = range.low(input) * cells;
        double high = range.high(input) * cells;
        Color usualLit = color.apply(input);
        double lowest = rising.test(input) ? first : 1;
        Color usualDark = track.apply(input);
        for (int i = 0; i < cells; i++) {
            // Which part of the cell is lit.
            double from = Math.max(0, Math.min(1, low - i));
            double to = Math.max(0, Math.min(1, high - i));
            boolean limit = zone != null && zone.contains(input, i, cells);
            Color full = limit ? zone.lit(input) : usualLit;
            Color lit = fade == null ? full : fade.of(input, full, i, high);
            Color dark = limit ? zone.unlit(input) : usualDark;
            double grown = growth.of(i, cells, range, input);
            double height = lowest * (1 - grown) + grown;
            double start = i * pitch + (gapBefore ? pitch - cell : 0);
            switch (last) {
                case GROWN -> grow(g, size, start, cell, height * (to - from), Drawing.mix(dark, lit, to - from));
                case MIXED -> fill(g, input, size, start, cell, height, Drawing.mix(dark, lit, to - from));
                case REACHED -> fill(g, input, size, start, cell, height, to > from ? lit : dark);
                case WHOLE -> {
                    if (to - from >= 0.5 || i < leastLit && high > low) {
                        fill(g, input, size, start, cell, height, lit);
                    } else {
                        fill(g, input, size, start + cell * (1 - unlit.length) / 2, cell * unlit.length,
                                height * unlit.height, height * (1 - unlit.height) / 2, dark);
                    }
                }
                case CUT -> {
                    fill(g, input, size, start, cell, height, dark);
                    if (to > from) {
                        fill(g, input, size, start + cell * from, cell * (to - from), height, lit);
                    }
                }
            }
        }
    }

    /** @param height of the bar that the dot has become, compared to the largest one */
    private void grow(Graphics2D g, Size size, double start, double thickness, double height, Color ink) {
        double middle = thickness / 2;
        double rise = height * ((upright ? size.width() : size.height()) - thickness);
        Drawing.line(g, upright
                ? new Line2D.Double(middle, size.height() - start - middle, middle + rise,
                        size.height() - start - middle)
                : new Line2D.Double(start + middle, size.height() - middle, start + middle,
                        size.height() - middle - rise),
                ink, thickness);
    }

    private void fill(Graphics2D g, StyleInput input, Size size, double start, double length, double height,
                      Color ink) {
        fill(g, input, size, start, length, height, 0, ink);
    }

    /**
     * @param height compared to the whole row
     * @param raised empty space below it, compared to the whole row
     */
    private void fill(Graphics2D g, StyleInput input, Size size, double start, double length, double height,
                      double raised, Color ink) {
        // Not more than round ends. Cells that are lower than long get flat ones.
        double corner = flatten ? corners.applyAsDouble(input) : Math.min(corners.applyAsDouble(input), length / 2);
        double whole = upright ? size.width() : size.height();
        double across = whole * height;
        double free = whole * raised;
        g.setColor(ink);
        g.fill(upright ? ShapePart.rounded(free, downwards ? start : size.height() - start - length, across, length,
                corner) : ShapePart.rounded(start, size.height() - free - across, length, across, corner));
    }
}
