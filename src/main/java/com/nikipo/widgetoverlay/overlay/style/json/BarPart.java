package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.style.Drawing;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;
import com.nikipo.widgetoverlay.overlay.widget.WidgetStyle.Size;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import java.util.function.ToIntFunction;

/** A bar that is filled up to the value, from the left, or from the bottom if it is "upright". */
final class BarPart extends SizedPart {

    private static final int MOST_CELLS = 200;

    private final ValueRange range;
    private final boolean upright;
    private final boolean alongLongerSide;
    private final ToDoubleFunction<StyleInput> corners;
    private final ToIntFunction<StyleInput> cells;
    private final double cellGap;
    private final ToDoubleFunction<StyleInput> cellCorners;
    private final boolean flatten;
    private final double least;
    private final boolean insidePanel;
    private final double tip;
    private final Predicate<StyleInput> mirrored;
    private final boolean apart;
    private final double softEnd;
    private final Function<StyleInput, Color> color;
    private final Function<StyleInput, Color> track;

    BarPart(Fields fields) {
        super(fields);
        range = ValueRange.read(fields);
        upright = fields.has("upright") && fields.flag("upright");
        // Instead of "upright", for a bar whose size is up to the user.
        alongLongerSide = fields.has("alongLongerSide") && fields.flag("alongLongerSide");
        corners = fields.numberOr("corners", 0);
        // More than one cell cuts the bar into parts with gaps between them, which have corners of their own.
        cells = fields.has("cells") ? fields.count("cells", MOST_CELLS) : null;
        cellGap = fields.has("cellGap") ? fields.constant("cellGap") : 0;
        cellCorners = fields.numberOr("cellCorners", 0);
        // Corners of a bar that is shorter than they are get flat instead of small.
        flatten = fields.has("flatten") && fields.flag("flatten");
        // The shortest length of the filled part, so that something is left at the end of the scale.
        least = fields.has("least") ? fields.constant("least") : 0;
        // Height of the thin end compared to the other one, for a level bar like a blade.
        tip = fields.has("tip") ? fields.opacity("tip") : 1;
        // Such a blade may begin at the right.
        mirrored = fields.has("mirrored") ? fields.condition("mirrored") : input -> false;
        // Whether the track ends where the filled part begins, which matters for see-through colours.
        apart = fields.has("apart") && fields.flag("apart");
        // Half the length over which the end fades, because a hard edge behind a text looks like a mistake.
        softEnd = fields.has("softEnd") ? fields.constant("softEnd") : 0;
        // Cut where the background of the widget has round corners, for bars along an edge.
        insidePanel = fields.has("insidePanel") && fields.flag("insidePanel");
        color = fields.color("color");
        track = fields.has("track") ? fields.color("track") : null;
    }

    @Override
    void paintArea(Graphics2D g, StyleInput input, Size size) {
        if (track != null) {
            fillCells(g, input, size, apart ? range.high(input) : 0, 1, track);
        }
        double length = upright(size) ? size.height() : size.width();
        double low = range.low(input);
        double high = least > 0 && range.known(input) ? Math.max(range.high(input), low + least / length)
                : range.high(input);
        if (high > low && length > 0) {
            if (softEnd > 0) {
                fillSoftly(g, input, size, high);
            } else {
                fillCells(g, input, size, low, high, color);
            }
        }
    }

    private boolean upright(Size size) {
        return alongLongerSide ? size.height() > size.width() : upright;
    }

    /** Cuts the bar into cells with gaps between them, and fills what lies between the two fractions. */
    private void fillCells(Graphics2D g, StyleInput input, Size size, double from, double to,
                           Function<StyleInput, Color> ink) {
        g.setColor(ink.apply(input));
        if (cells == null) {
            fill(g, shape(input, size, from, to, corners));
            return;
        }
        int count = cells.applyAsInt(input);
        boolean upright = upright(size);
        double length = upright ? size.height() : size.width();
        double gap = Math.min(cellGap, length / count / 3);
        double pitch = (length + gap) / count;
        for (int i = 0; i < count; i++) {
            double start = Math.max(from * length, i * pitch);
            double end = Math.min(to * length, i * pitch + pitch - gap);
            // Less than half a pixel would only look like dirt.
            if (end - start > 0.5) {
                double radius = Math.min((count == 1 ? corners : cellCorners).applyAsDouble(input),
                        Math.min(end - start, upright ? size.width() : size.height()) / 2);
                PanelEdge.paintInContent(g, (own, x, y) -> fill(own, upright
                        ? ShapePart.rounded(x, y + length - end, size.width(), end - start, radius)
                        : ShapePart.rounded(x + start, y, end - start, size.height(), radius)));
            }
        }
    }

    /** Fills from the start of the bar and keeps the shape of the whole bar. */
    private void fillSoftly(Graphics2D g, StyleInput input, Size size, double to) {
        boolean upright = upright(size);
        double length = upright ? size.height() : size.width();
        // A full bar ends sharply at its edge.
        double before = length * to - (to < 1 ? softEnd : 0.1);
        double after = length * to + (to < 1 ? softEnd : 0);
        Color ink = color.apply(input);
        Color nothing = Drawing.faded(ink, 0);
        g.setPaint(upright
                ? new GradientPaint(0, (float) (length - before), ink, 0, (float) (length - after), nothing)
                : new GradientPaint((float) before, 0, ink, (float) after, 0, nothing));
        g.fill(shape(input, size, 0, 1, corners));
    }

    private void fill(Graphics2D g, Shape shape) {
        if (insidePanel) {
            PanelEdge.fill(g, shape);
        } else {
            g.fill(shape);
        }
    }

    private Shape shape(StyleInput input, Size size, double from, double to, ToDoubleFunction<StyleInput> radius) {
        if (tip < 1) {
            return ShapePart.blade(size, tip, from, to, mirrored.test(input));
        }
        boolean upright = upright(size);
        double width = upright ? size.width() : size.width() * (to - from);
        double height = upright ? size.height() * (to - from) : size.height();
        double corner = radius.applyAsDouble(input);
        if (!flatten) {
            corner = Math.min(corner, Math.min(width, height) / 2);
        }
        return ShapePart.rounded(upright ? 0 : size.width() * from, upright ? size.height() * (1 - to) : 0,
                width, height, corner);
    }
}
