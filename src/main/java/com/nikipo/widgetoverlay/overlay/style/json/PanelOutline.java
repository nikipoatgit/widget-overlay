package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.widget.StyleInput;

import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.function.Predicate;

/**
 * A background with another outline than a rectangle or a circle, for dials that show only a part of a circle. It
 * keeps the round corners that the user sets.
 *
 * @param mirrored whether left and right are exchanged
 * @param radius   of the bent top around the content for ARCHED, or of the corners for SQUARE
 * @param when     whether it is used; if not, the background keeps the usual outline
 */
record PanelOutline(Form form, Predicate<StyleInput> mirrored, double radius, Predicate<StyleInput> when) {

    private enum Form {
        /** A quarter of a circle around the lower left corner. */
        QUARTER,
        /** The top is half a circle. */
        ROUND_TOP,
        /** The left side is half a circle. */
        ROUND_LEFT,
        /** The left side is half a circle inside the border, and only the right corners are those of the user. */
        BAND,
        /** The top is a part of a large circle. */
        ARCHED,
        /** A square with fixed round corners, instead of a circle. */
        SQUARE,
        /** A circle at the left end and one at the right end. */
        TWO_DISCS
    }

    static PanelOutline read(Fields fields) {
        Form form = fields.word("form", Form.class);
        return new PanelOutline(form, fields.has("mirrored") ? fields.condition("mirrored") : input -> false,
                form == Form.ARCHED || form == Form.SQUARE ? fields.constant("radius") : 0,
                fields.condition("when"));
    }

    /**
     * @param usual the outline as the user sets it up
     * @param inset distance from the edge to the content
     */
    Shape shape(StyleInput input, Shape usual, double width, double height, double inset) {
        if (!when.test(input)) {
            return usual;
        }
        boolean flipped = mirrored.test(input);
        return switch (form) {
            case QUARTER -> inside(usual, new Area(new Ellipse2D.Double(flipped ? 0 : -width, 0, 2 * width,
                    2 * height)));
            case ROUND_TOP -> inside(usual, joined(new Ellipse2D.Double(0, 0, width, width),
                    new Rectangle2D.Double(0, width / 2, width, height)));
            case ROUND_LEFT -> inside(usual, joined(new Ellipse2D.Double(flipped ? width - height : 0, 0, height,
                    height), new Rectangle2D.Double(flipped ? -height / 2 : height / 2, 0, width, height)));
            case BAND -> flipped ? mirror(band(usual), width) : band(usual);
            case ARCHED -> arched(usual, width, height, Math.max(width / 2, radius + inset));
            case SQUARE -> {
                double edge = usual.getBounds2D().getX();
                double length = width - 2 * edge;
                yield new RoundRectangle2D.Double(edge, edge, length, length, 2 * radius, 2 * radius);
            }
            case TWO_DISCS -> {
                double edge = usual.getBounds2D().getY();
                double size = height - 2 * edge;
                Path2D discs = new Path2D.Double();
                discs.append(new Ellipse2D.Double(edge, edge, size, size), false);
                discs.append(new Ellipse2D.Double(width - edge - size, edge, size, size), false);
                yield discs;
            }
        };
    }

    private static Shape band(Shape usual) {
        Rectangle2D box = usual.getBounds2D();
        double height = box.getHeight();
        double corner = usual instanceof RoundRectangle2D rounded ? Math.min(rounded.getArcWidth(), height) : 0;
        double right = box.getMaxX() - corner;
        Path2D shape = new Path2D.Double();
        shape.append(new Arc2D.Double(box.getX(), box.getY(), height, height, 270, -180, Arc2D.OPEN), true);
        shape.append(new Arc2D.Double(right, box.getY(), corner, corner, 90, -90, Arc2D.OPEN), true);
        shape.append(new Arc2D.Double(right, box.getMaxY() - corner, corner, corner, 0, -90, Arc2D.OPEN), true);
        shape.closePath();
        return shape;
    }

    private static Shape mirror(Shape shape, double width) {
        return new AffineTransform(-1, 0, 0, 1, width, 0).createTransformedShape(shape);
    }

    private static Area joined(Shape one, Shape other) {
        Area area = new Area(one);
        area.add(new Area(other));
        return area;
    }

    private static Area inside(Shape usual, Area area) {
        area.intersect(new Area(usual));
        return area;
    }

    private static Shape arched(Shape usual, double width, double height, double radius) {
        double corner = usual instanceof RoundRectangle2D box ? box.getArcWidth() / 2 : 0;
        // Where the arc would meet the sides.
        double side = depth(radius, width / 2);
        double bend = Math.min(corner, (height - side) / 2);
        double end = Math.toDegrees(Math.asin((width / 2 - bend) / radius));
        Path2D shape = new Path2D.Double(new Arc2D.Double(width / 2 - radius, 0, 2 * radius, 2 * radius,
                90 + end, -2 * end, Arc2D.OPEN));
        shape.quadTo(width, side, width, side + bend);
        shape.lineTo(width, height - bend);
        shape.quadTo(width, height, width - bend, height);
        shape.lineTo(bend, height);
        shape.quadTo(0, height, 0, height - bend);
        shape.lineTo(0, side + bend);
        shape.quadTo(0, side, bend, depth(radius, width / 2 - bend));
        shape.closePath();
        return shape;
    }

    /** How far the circle is below its top at a distance from the middle. */
    private static double depth(double radius, double x) {
        return radius - Math.sqrt(radius * radius - x * x);
    }
}
