package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.style.Drawing;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;
import com.nikipo.widgetoverlay.overlay.widget.WidgetStyle.Size;

import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

/**
 * Parts beside, below or behind each other, as large as they need. Hidden and empty ones take no room.
 *
 * <p>A box is as large as its parts, at least "minWidth" and "minHeight", or exactly "width" and "height". With
 * "fill" it takes all the room that the box around it offers. One that has a part with "grow" does so too, in
 * its own direction, because that part takes what the others leave.
 */
final class BoxPart implements Part {

    private enum Direction {
        ROW, COLUMN, LAYERS
    }

    /**
     * @param gap      the space behind it, if another part follows
     * @param slim     whether it may stick out of the box across its direction instead of making it larger
     * @param front    whether it is drawn after the others, for parts that may stick out over their neighbours
     * @param align    where it is in its cell, which only matters across the box, in layers, and for "grow"
     * @param shiftX   moves only the drawing, without any effect on the others
     */
    private record Child(Part part, Predicate<StyleInput> when, ToDoubleFunction<StyleInput> gap, boolean grow,
                         boolean limited, boolean slim, boolean front, Function<StyleInput, Double> align,
                         Function<StyleInput, Double> vertical,
                         ToDoubleFunction<StyleInput> shiftX) {
    }

    /** The place of a part along the direction of the box. */
    private record Cell(Child child, Size room, Size size, double start, double length) {
    }

    private final Direction direction;
    private final List<Child> children;
    private final Function<StyleInput, Double> align;
    private final Function<StyleInput, Double> vertical;
    private final ToDoubleFunction<StyleInput> width;
    private final ToDoubleFunction<StyleInput> height;
    private final ToDoubleFunction<StyleInput> minWidth;
    private final ToDoubleFunction<StyleInput> minHeight;
    private final ToDoubleFunction<StyleInput> paddingX;
    private final ToDoubleFunction<StyleInput> paddingY;
    private final boolean fill;
    private final boolean grows;
    private final Predicate<StyleInput> reversed;
    private final boolean upright;
    private final Part background;

    private BoxPart(Fields fields, Direction direction) {
        this.direction = direction;
        align = Parts.align(fields);
        vertical = Parts.vertical(fields);
        // NaN stands for "as large as needed".
        width = fields.numberOr("width", Double.NaN);
        height = fields.numberOr("height", Double.NaN);
        minWidth = fields.numberOr("minWidth", 0);
        minHeight = fields.numberOr("minHeight", 0);
        paddingX = fields.numberOr("paddingX", 0);
        paddingY = fields.numberOr("paddingY", 0);
        fill = fields.has("fill") && fields.flag("fill");
        // The last part comes first, and what is aligned along the box moves to the other end.
        reversed = fields.has("reversed") ? fields.condition("reversed") : input -> false;
        // Turned back in a flipped widget, so that left stays left.
        upright = fields.has("upright") && fields.flag("upright");
        background = fields.has("background") ? fields.object("background", Parts::read) : null;
        ToDoubleFunction<StyleInput> gap = fields.numberOr("gap", 0);
        children = fields.list("parts", part -> new Child(Parts.read(part), part.condition("when"),
                part.has("gap") ? part.number("gap") : gap, part.has("grow") && part.flag("grow"),
                part.has("limited") && part.flag("limited"),
                part.has("slim") && part.flag("slim"), part.has("front") && part.flag("front"),
                part.has("align") ? Parts.align(part) : align,
                part.has("vertical") ? Parts.vertical(part) : vertical, part.numberOr("shiftX", 0)));
        grows = children.stream().anyMatch(Child::grow);
    }

    static Part row(Fields fields) {
        return new BoxPart(fields, Direction.ROW);
    }

    static Part column(Fields fields) {
        return new BoxPart(fields, Direction.COLUMN);
    }

    static Part layers(Fields fields) {
        return new BoxPart(fields, Direction.LAYERS);
    }

    @Override
    public Size size(StyleInput input) {
        return size(input, UNLIMITED);
    }

    @Override
    public void paint(Graphics2D g, StyleInput input) {
        paint(g, input, UNLIMITED);
    }

    @Override
    public Size size(StyleInput input, Size room) {
        double knownWidth = known(width.applyAsDouble(input), room.width(), fill || grows && direction == Direction.ROW,
                minWidth.applyAsDouble(input));
        double knownHeight = known(height.applyAsDouble(input), room.height(),
                fill || grows && direction == Direction.COLUMN, minHeight.applyAsDouble(input));
        double aroundX = 2 * paddingX.applyAsDouble(input);
        double aroundY = 2 * paddingY.applyAsDouble(input);
        Size content = content(cells(input, new Size(knownWidth - aroundX, knownHeight - aroundY)));
        if (content.equals(POINT) && !Double.isFinite(knownWidth + knownHeight)) {
            // Padding alone is not worth showing.
            aroundX = 0;
            aroundY = 0;
        }
        return new Size(
                Double.isFinite(knownWidth) ? knownWidth
                        : Math.max(minWidth.applyAsDouble(input), content.width() + aroundX),
                Double.isFinite(knownHeight) ? knownHeight
                        : Math.max(minHeight.applyAsDouble(input), content.height() + aroundY));
    }

    private static double known(double wanted, double room, boolean filling, double least) {
        return !Double.isNaN(wanted) ? wanted : filling ? Math.max(least, room) : Double.POSITIVE_INFINITY;
    }

    @Override
    public void paint(Graphics2D g, StyleInput input, Size room) {
        Size size = size(input, room);
        Graphics2D own = upright ? Drawing.unflipped(g, 0, size.width()) : (Graphics2D) g.create();
        if (background != null) {
            paint(own, background, input, size, 0, 0);
        }
        double left = paddingX.applyAsDouble(input);
        double top = paddingY.applyAsDouble(input);
        Size inner = new Size(size.width() - 2 * left, size.height() - 2 * top);
        List<Cell> cells = cells(input, inner);
        boolean whole = cells.stream().anyMatch(cell -> cell.child.grow);
        double used = whole ? main(inner) : main(content(cells));
        // What is left over when no part grows.
        boolean backwards = reversed.test(input);
        double side = (direction == Direction.ROW ? align : vertical).apply(input);
        double before = direction == Direction.LAYERS ? 0 : (main(inner) - used) * (backwards ? 1 - side : side);
        List<Cell> order = new ArrayList<>(cells);
        order.sort(Comparator.comparing(cell -> cell.child.front));
        for (Cell cell : order) {
            double start = before + (backwards ? used - cell.start - cell.length : cell.start);
            boolean row = direction == Direction.ROW;
            double x = row ? start : 0;
            double y = row ? 0 : start;
            double cellWidth = row ? cell.length : inner.width();
            double cellHeight = row ? inner.height() : cell.length;
            double alignX = cell.child.align.apply(input);
            double alignY = cell.child.vertical.apply(input);
            paint(own, cell.child.part, input, cell.room,
                    left + x + (cellWidth - cell.size.width()) * (row && backwards ? 1 - alignX : alignX)
                            + cell.child.shiftX.applyAsDouble(input),
                    top + y + (cellHeight - cell.size.height())
                            * (direction == Direction.COLUMN && backwards ? 1 - alignY : alignY));
        }
        own.dispose();
    }

    private static void paint(Graphics2D g, Part part, StyleInput input, Size room, double x, double y) {
        Graphics2D own = (Graphics2D) g.create();
        own.translate(x, y);
        part.paint(own, input, room);
        own.dispose();
    }

    /** Measures the parts and puts them one after the other. */
    private List<Cell> cells(StyleInput input, Size inner) {
        double all = main(inner);
        boolean layers = direction == Direction.LAYERS;
        Size free = layers ? inner : along(Double.POSITIVE_INFINITY, inner);
        List<Child> shown = new ArrayList<>();
        List<Size> sizes = new ArrayList<>();
        double used = 0;
        double gap = 0;
        int growing = 0;
        List<Size> rooms = new ArrayList<>();
        for (Child child : children) {
            if (child.when.test(input)) {
                Size offered = child.limited && !layers ? along(Math.max(0, all - used - gap), inner) : free;
                Size size = child.grow && !layers ? POINT : child.part.size(input, offered);
                if (child.grow || layers || main(size) > 0) {
                    shown.add(child);
                    sizes.add(size);
                    rooms.add(offered);
                    used += gap + main(size);
                    gap = child.gap.applyAsDouble(input);
                    growing += child.grow ? 1 : 0;
                }
            }
        }
        // May be negative. A part then sticks out at the side away from which it is aligned.
        double share = (all - used) / Math.max(1, growing);
        List<Cell> cells = new ArrayList<>();
        double start = 0;
        for (int i = 0; i < shown.size(); i++) {
            Child child = shown.get(i);
            Size size = sizes.get(i);
            if (layers) {
                cells.add(new Cell(child, free, size, 0, Double.isFinite(all) ? all : size.height()));
                continue;
            }
            Size room = rooms.get(i);
            double length = main(size);
            if (child.grow) {
                room = along(Math.max(0, share), inner);
                size = child.part.size(input, room);
                length = Double.isFinite(share) ? share : main(size);
            }
            cells.add(new Cell(child, room, size, start, length));
            start += length + child.gap.applyAsDouble(input);
        }
        return cells;
    }

    private Size content(List<Cell> cells) {
        double length = 0;
        double across = 0;
        for (Cell cell : cells) {
            if (cell.child.slim && direction == Direction.LAYERS) {
                continue;
            }
            length = Math.max(length, cell.start + cell.length);
            if (cell.child.slim) {
                continue;
            }
            across = Math.max(across, direction == Direction.ROW ? cell.size.height() : cell.size.width());
        }
        return direction == Direction.ROW ? new Size(length, across) : new Size(across, length);
    }

    private double main(Size size) {
        return direction == Direction.ROW ? size.width() : size.height();
    }

    /** A size with this length in the direction of the box. */
    private Size along(double length, Size other) {
        return direction == Direction.ROW ? new Size(length, other.height()) : new Size(other.width(), length);
    }
}
