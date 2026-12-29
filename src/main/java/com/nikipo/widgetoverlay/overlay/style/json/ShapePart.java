package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.style.Drawing;
import com.nikipo.widgetoverlay.overlay.style.Icon;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;
import com.nikipo.widgetoverlay.overlay.widget.WidgetStyle.Size;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import java.util.function.ToIntFunction;

/** Simple shapes in one colour. */
final class ShapePart {

    private ShapePart() {
    }

    /** Room between other parts. With "textSize" and "font" it is as high as the capital letters of such a text. */
    static Part space(Fields fields) {
        if (fields.has("textSize")) {
            ToDoubleFunction<StyleInput> textSize = fields.numberFrom(1, "textSize");
            Typeface typeface = Typeface.read(fields);
            return new Part() {
                @Override
                public Size size(StyleInput input) {
                    return new Size(0, typeface.of(input, textSize.applyAsDouble(input)).capitalHeight());
                }

                @Override
                public void paint(Graphics2D g, StyleInput input) {
                    // Stays empty.
                }
            };
        }
        return new SizedPart(fields) {
            @Override
            void paintArea(Graphics2D g, StyleInput input, Size size) {
                // Stays empty.
            }
        };
    }

    /** The room between two parts of the length of a bar whose lower edge rises towards the end, up to a thin tip. */
    static Path2D blade(Size size, double tip, double from, double to, boolean mirrored) {
        double length = mirrored ? -size.width() : size.width();
        double start = mirrored ? size.width() : 0;
        Path2D blade = new Path2D.Double();
        blade.moveTo(start + from * length, 0);
        blade.lineTo(start + to * length, 0);
        blade.lineTo(start + to * length, size.height() * (1 - (1 - tip) * to));
        blade.lineTo(start + from * length, size.height() * (1 - (1 - tip) * from));
        blade.closePath();
        return blade;
    }

    /** A whole {@link #blade}. "tip" is its thin end compared to the other one. {@link BarPart} has the same fields. */
    static Part blade(Fields fields) {
        double tip = fields.opacity("tip");
        Predicate<StyleInput> mirrored = fields.has("mirrored") ? fields.condition("mirrored") : input -> false;
        Function<StyleInput, Color> color = fields.color("color");
        return new SizedPart(fields) {
            @Override
            void paintArea(Graphics2D g, StyleInput input, Size size) {
                g.setColor(color.apply(input));
                g.fill(blade(size, tip, 0, 1, mirrored.test(input)));
            }
        };
    }

    /**
     * "corners" is their radius. A large one gives round ends. "notch" is the depth of a cut in the right end, which
     * makes a flag, and has no round corners.
     */
    static Part rectangle(Fields fields) {
        ToDoubleFunction<StyleInput> corners = fields.numberOr("corners", 0);
        ToDoubleFunction<StyleInput> notch = fields.numberOr("notch", 0);
        return area(fields, (input, area) -> {
            if (notch.applyAsDouble(input) > 0) {
                return flag(area, notch.applyAsDouble(input));
            }
            return rounded(area.getX(), area.getY(), area.getWidth(), area.getHeight(), corners.applyAsDouble(input));
        });
    }

    /** A rectangle with round corners. Java2D draws plain ones a little sharper. */
    static Shape rounded(double x, double y, double width, double height, double radius) {
        return radius <= 0 ? new Rectangle2D.Double(x, y, width, height)
                : new RoundRectangle2D.Double(x, y, width, height, 2 * radius, 2 * radius);
    }

    private static Shape flag(Rectangle2D area, double notch) {
        Path2D path = new Path2D.Double();
        path.moveTo(area.getMinX(), area.getMinY());
        path.lineTo(area.getMaxX(), area.getMinY());
        path.lineTo(area.getMaxX() - notch, area.getCenterY());
        path.lineTo(area.getMaxX(), area.getMaxY());
        path.lineTo(area.getMinX(), area.getMaxY());
        path.closePath();
        return path;
    }

    /** With "band", only a level band of this height across its middle is left, like a flag on a round dial. */
    static Part ellipse(Fields fields) {
        ToDoubleFunction<StyleInput> band = fields.numberOr("band", Double.POSITIVE_INFINITY);
        return area(fields, (input, area) -> {
            Shape whole = new Ellipse2D.Double(area.getX(), area.getY(), area.getWidth(), area.getHeight());
            double height = band.applyAsDouble(input);
            if (height >= area.getHeight()) {
                return whole;
            }
            Area part = new Area(whole);
            part.intersect(new Area(new Rectangle2D.Double(area.getX(), area.getCenterY() - height / 2,
                    area.getWidth(), height)));
            return part;
        });
    }

    /**
     * A filled shape, or only its outline of the thickness "line", which stays inside the shape. With
     * "insidePanel" it is cut where the background of the widget has round corners. "fadeEnds" is the part of the
     * width at each end on which it disappears.
     */
    private static Part area(Fields fields, BiFunction<StyleInput, Rectangle2D, Shape> shape) {
        Function<StyleInput, Color> color = fields.color("color");
        ToDoubleFunction<StyleInput> line = fields.numberOr("line", 0);
        boolean insidePanel = fields.has("insidePanel") && fields.flag("insidePanel");
        double fadeEnds = fields.fadeEnds();
        return new SizedPart(fields) {
            @Override
            void paintArea(Graphics2D g, StyleInput input, Size size) {
                PanelEdge.paintInContent(g, (own, x, y) -> paintAt(own, input,
                        new Rectangle2D.Double(x, y, size.width(), size.height())));
            }

            private void paintAt(Graphics2D g, StyleInput input, Rectangle2D area) {
                double width = line.applyAsDouble(input);
                Shape outline = shape.apply(input, new Rectangle2D.Double(area.getX() + width / 2,
                        area.getY() + width / 2, area.getWidth() - width, area.getHeight() - width));
                if (width > 0) {
                    // An outline without anything inside is a line with round ends.
                    Rectangle2D inner = outline.getBounds2D();
                    if (inner.getWidth() == 0 || inner.getHeight() == 0) {
                        outline = new Line2D.Double(inner.getX(), inner.getY(), inner.getMaxX(), inner.getMaxY());
                    }
                    Drawing.line(g, outline, color.apply(input), width);
                    return;
                }
                g.setPaint(Drawing.fadingEnds(color.apply(input), area.getX(), area.getMaxX(), fadeEnds));
                if (insidePanel) {
                    PanelEdge.fill(g, outline);
                } else {
                    g.fill(outline);
                }
            }
        };
    }

    /** A line with round ends from the place of the part to another point, or with "flat" ends. */
    static Part line(Fields fields) {
        ToDoubleFunction<StyleInput> x = fields.numberOr("toX", 0);
        ToDoubleFunction<StyleInput> y = fields.numberOr("toY", 0);
        ToDoubleFunction<StyleInput> width = fields.numberFrom(0, "width");
        Function<StyleInput, Color> color = fields.color("color");
        int cap = fields.has("flat") && fields.flag("flat") ? BasicStroke.CAP_BUTT : BasicStroke.CAP_ROUND;
        return (g, input) -> {
            g.setColor(color.apply(input));
            g.setStroke(new BasicStroke((float) width.applyAsDouble(input), cap, BasicStroke.JOIN_ROUND));
            g.draw(new Line2D.Double(0, 0, x.applyAsDouble(input), y.applyAsDouble(input)));
        };
    }

    /**
     * An arc around the place of the part. 0 degrees is up and 90 is right. With "filled", only the part up to
     * the value is drawn, see {@link ValueRange}. Instead of "sweep", the length can be an angle "by" that the
     * widget shows, such as the roll; -1 as "times" lets it run the other way.
     * {@link ArcLook} has the fields for its look.
     */
    static Part arc(Fields fields) {
        // The middle of the line.
        ToDoubleFunction<StyleInput> radius = fields.numberFrom(0, "radius");
        ToDoubleFunction<StyleInput> start = fields.number("start");
        ToDoubleFunction<StyleInput> sweep = fields.has("by") ? shownAngle(fields) : fields.number("sweep");
        ToDoubleFunction<StyleInput> width = fields.numberFrom(0, "width");
        ArcLook look = ArcLook.read(fields);
        ValueRange filled = fields.has("filled") ? fields.object("filled", ValueRange::read) : null;
        return (g, input) -> {
            double from = filled == null ? 0 : filled.start(input);
            double to = filled == null ? 1 : filled.end(input);
            double whole = sweep.applyAsDouble(input);
            if (Double.isFinite(whole) && (filled == null || filled.known(input))) {
                look.paint(g, input, radius.applyAsDouble(input), start.applyAsDouble(input) + whole * from,
                        whole * (to - from), width.applyAsDouble(input));
            }
        };
    }

    private static ToDoubleFunction<StyleInput> shownAngle(Fields fields) {
        ToDoubleFunction<StyleInput> angle = Angle.read(fields, "by");
        double times = fields.has("times") ? fields.constant("times") : 1;
        return input -> angle.applyAsDouble(input) * times;
    }

    /**
     * The icon of what the widget shows, or the one from the field "icon". Its size is "size", or as "share" a
     * fraction of the room that the box around it offers. With "disc", an object with "size" and "color", it lies in
     * the middle of a round plate.
     */
    static Part icon(Fields fields) {
        Icon icon = fields.icon();
        ToDoubleFunction<StyleInput> size = fields.has("share") ? null : fields.number("size");
        double share = size == null ? fields.opacity("share") : 0;
        Function<StyleInput, Color> color = fields.color("color");
        Disc disc = fields.has("disc") ? fields.object("disc", Disc::read) : null;
        return new Part() {
            @Override
            public Size size(StyleInput input) {
                return size(input, UNLIMITED);
            }

            @Override
            public Size size(StyleInput input, Size room) {
                if (disc != null) {
                    double whole = disc.size.applyAsDouble(input);
                    return new Size(whole, whole);
                }
                return own(input, room);
            }

            private Size own(StyleInput input, Size room) {
                double least = Math.min(room.width(), room.height());
                double side = size != null ? size.applyAsDouble(input) : Double.isFinite(least) ? least * share : 0;
                return new Size(side, side);
            }

            @Override
            public void paint(Graphics2D g, StyleInput input) {
                paint(g, input, UNLIMITED);
            }

            @Override
            public void paint(Graphics2D g, StyleInput input, Size room) {
                double own = own(input, room).width();
                double whole = size(input, room).width();
                PanelEdge.paintInContent(g, (part, x, y) -> {
                    if (disc != null) {
                        part.setColor(disc.color.apply(input));
                        part.fill(new Ellipse2D.Double(x, y, whole, whole));
                    }
                    icon.draw(part, x + (whole - own) / 2, y + (whole - own) / 2, own, color.apply(input));
                });
            }
        };
    }

    private record Disc(ToDoubleFunction<StyleInput> size, Function<StyleInput, Color> color) {

        static Disc read(Fields fields) {
            return new Disc(fields.number("size"), fields.color("color"));
        }
    }

    /** A closed outline through points given as x, y, x, y. */
    static Part polygon(Fields fields) {
        Function<StyleInput, Path2D> points = points(fields, 3);
        Function<StyleInput, Color> color = fields.color("color");
        return (g, input) -> {
            Path2D path = points.apply(input);
            path.closePath();
            g.setColor(color.apply(input));
            g.fill(path);
        };
    }

    /**
     * An open line with round ends and corners through points given as x, y, x, y, such as a bent wing. Instead of
     * "points" there may be "lines", a list of such lines that are drawn as one, such as an arrow.
     */
    static Part polyline(Fields fields) {
        List<Function<StyleInput, Path2D>> lines = fields.has("lines")
                ? fields.list("lines", line -> points(line, 2)) : List.of(points(fields, 2));
        ToDoubleFunction<StyleInput> width = fields.numberFrom(0, "width");
        Function<StyleInput, Color> color = fields.color("color");
        return (g, input) -> {
            // See-through colours do not add up where parts of one path meet.
            Path2D path = new Path2D.Double();
            lines.forEach(line -> path.append(line.apply(input), false));
            Drawing.line(g, path, color.apply(input), width.applyAsDouble(input));
        };
    }

    private static Function<StyleInput, Path2D> points(Fields fields, int least) {
        List<ToDoubleFunction<StyleInput>> points = fields.numbers("points");
        if (points.size() < 2 * least || points.size() % 2 != 0) {
            throw fields.error("points", "must be at least " + least + " pairs of x and y");
        }
        return input -> {
            Path2D path = new Path2D.Double();
            path.moveTo(points.get(0).applyAsDouble(input), points.get(1).applyAsDouble(input));
            for (int i = 2; i < points.size(); i += 2) {
                path.lineTo(points.get(i).applyAsDouble(input), points.get(i + 1).applyAsDouble(input));
            }
            return path;
        };
    }

    /**
     * Circles around the place of the part at equal distances, such as a target or a radar. The largest has the
     * "radius" to its outer edge. With "cross", lines go through the middle.
     */
    static Part rings(Fields fields) {
        ToIntFunction<StyleInput> count = fields.count("count", 50);
        ToDoubleFunction<StyleInput> radius = fields.numberFrom(0, "radius");
        ToDoubleFunction<StyleInput> width = fields.numberFrom(0, "width");
        boolean cross = fields.has("cross") && fields.flag("cross");
        Function<StyleInput, Color> color = fields.color("color");
        return (g, input) -> {
            double thick = width.applyAsDouble(input);
            double outer = radius.applyAsDouble(input) - thick / 2;
            int rings = count.applyAsInt(input);
            for (int i = 1; i <= rings; i++) {
                double ring = outer * i / rings;
                Drawing.line(g, new Ellipse2D.Double(-ring, -ring, 2 * ring, 2 * ring), color.apply(input), thick);
            }
            if (cross) {
                Drawing.line(g, new Line2D.Double(-outer, 0, outer, 0), color.apply(input), thick);
                Drawing.line(g, new Line2D.Double(0, -outer, 0, outer), color.apply(input), thick);
            }
        };
    }

    /** A triangle whose tip is at the place of the part. */
    static Part pointer(Fields fields) {
        ToDoubleFunction<StyleInput> size = fields.number("size");
        ToDoubleFunction<StyleInput> angle = fields.number("angle");
        Function<StyleInput, Color> color = fields.color("color");
        return (g, input) -> Drawing.pointer(g, 0, 0, size.applyAsDouble(input), angle.applyAsDouble(input),
                color.apply(input));
    }
}
