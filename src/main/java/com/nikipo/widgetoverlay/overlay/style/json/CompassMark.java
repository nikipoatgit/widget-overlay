package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.style.Compass;
import com.nikipo.widgetoverlay.overlay.style.Drawing;
import com.nikipo.widgetoverlay.overlay.style.Lettering;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

/**
 * One kind of mark of a compass, such as all short lines or all letters. Marks stand at every so many degrees.
 *
 * @param every         rounded to an angle that divides the circle evenly
 * @param multipleOf    only at these angles; again rounded
 * @param notMultipleOf never at these
 * @param opacity       of all these marks, on top of the one of their colour
 * @param clear         makes room for an arrow at the value, or null
 * @param main          true for only at the main angles of a strip, false for only between them; null for both
 */
record CompassMark(Predicate<StyleInput> when, ToDoubleFunction<StyleInput> every,
                   List<ToDoubleFunction<StyleInput>> multipleOf, List<ToDoubleFunction<StyleInput>> notMultipleOf,
                   Boolean main, Function<StyleInput, Color> color, double opacity, Fade fade, Clear clear,
                   Shape shape) {

    static CompassMark read(Fields fields) {
        return new CompassMark(fields.condition("when"), fields.number("every"),
                fields.has("multipleOf") ? fields.numbers("multipleOf") : List.of(),
                fields.has("notMultipleOf") ? fields.numbers("notMultipleOf") : List.of(),
                fields.has("main") ? fields.flag("main") : null,
                fields.color("color"), fields.has("opacity") ? fields.opacity("opacity") : 1,
                fields.has("fade") ? fields.object("fade", Fade::read) : null,
                fields.has("clear") ? fields.object("clear", Clear::read) : null, shape(fields));
    }

    private static Shape shape(Fields fields) {
        if (fields.has("segment")) {
            ToDoubleFunction<StyleInput> every = fields.number("every");
            return fields.object("segment", one -> Segment.read(one, every));
        }
        return fields.has("line") ? fields.object("line", Line::read)
                : fields.has("arc") ? fields.object("arc", Arc::read)
                        : fields.has("dot") ? fields.object("dot", Dot::read) : fields.object("text", Text::read);
    }

    int step(StyleInput input) {
        return Compass.step(every.applyAsDouble(input));
    }

    boolean isAt(int degrees, StyleInput input) {
        return multipleOf.stream().allMatch(angle -> isMultiple(degrees, angle, input))
                && notMultipleOf.stream().noneMatch(angle -> isMultiple(degrees, angle, input));
    }

    /** 360 is no step between marks, but tells north from the others. */
    private static boolean isMultiple(int degrees, ToDoubleFunction<StyleInput> angle, StyleInput input) {
        double wanted = angle.applyAsDouble(input);
        return degrees % (wanted >= 180 ? (int) Math.min(wanted, 360) : Compass.step(wanted)) == 0;
    }

    /**
     * Draws the mark. Up on the picture is outwards.
     *
     * @param x        its place
     * @param distance from the middle of the compass, in the same unit as its end
     * @param end      of the visible part
     */
    void paint(Graphics2D g, StyleInput input, int degrees, double x, double distance, double end,
               double strength) {
        double visible = strength * opacity * (clear == null ? 1 : clear.opacity(input, degrees)) * (fade == null ? 1
                : fade.opacity(input, Math.abs(distance), end, shape.halfWidth(input, degrees)));
        if (visible > 0) {
            shape.paint(g, input, degrees, x, Drawing.faded(color.apply(input), visible));
        }
    }

    /**
     * How marks disappear close to the value.
     *
     * @param within degrees from the value within which nothing is left
     * @param over   further degrees until the mark is fully visible
     */
    record Clear(ToDoubleFunction<StyleInput> value, double within, double over) {

        static Clear read(Fields fields) {
            return new Clear(fields.numberReading()::value, fields.constant("within"),
                    Math.max(0.001, fields.constant("over")));
        }

        double opacity(StyleInput input, int degrees) {
            double arrow = value.applyAsDouble(input);
            return Double.isNaN(arrow) ? 1 : Math.max(0, Math.min(1,
                    (Math.abs(Math.IEEEremainder(degrees - arrow, 360)) - within) / over));
        }
    }

    /**
     * How marks disappear towards the ends of the compass. Lengths are in degrees on a round one.
     *
     * @param margin    from the end to where nothing is left
     * @param over      length of the way from full to nothing
     * @param part      the same, compared to what is left of the half without the margin; counts if above 0
     * @param partOfAll the same, compared to the whole half; counts if above 0
     * @param wholeText whether a text is gone before its first letter comes to the margin
     * @param cut       whether a mark disappears at once where it would stick out of the end
     */
    record Fade(ToDoubleFunction<StyleInput> margin, ToDoubleFunction<StyleInput> over, double part,
                double partOfAll, boolean wholeText, boolean cut) {

        static Fade read(Fields fields) {
            boolean relative = fields.has("part") || fields.has("partOfAll");
            return new Fade(fields.numberOr("margin", 0), relative ? input -> 0 : fields.numberFrom(0.001, "over"),
                    fields.has("part") ? fields.opacity("part") : 0,
                    fields.has("partOfAll") ? fields.opacity("partOfAll") : 0,
                    fields.has("wholeText") && fields.flag("wholeText"),
                    fields.has("cut") && fields.flag("cut"));
        }

        double opacity(StyleInput input, double distance, double end, double halfWidth) {
            if (cut && distance >= end - halfWidth) {
                return 0;
            }
            double outer = end - margin.applyAsDouble(input) - (wholeText ? halfWidth : 0);
            double way = part > 0 ? part * outer : partOfAll > 0 ? partOfAll * end : over.applyAsDouble(input);
            return outer <= distance ? 0 : Math.min(1, (outer - distance) / way);
        }
    }

    /** What stands at the angle. */
    sealed interface Shape {

        default double halfWidth(StyleInput input, int degrees) {
            return 0;
        }

        void paint(Graphics2D g, StyleInput input, int degrees, double x, Color color);

        /** Whether it stays upright on a round compass. */
        default boolean upright() {
            return false;
        }

        /** Distance outwards from the middle of a round compass. */
        default double at(StyleInput input) {
            return 0;
        }
    }

    /**
     * @param from        distance outwards of one end
     * @param insidePanel whether it is cut where the background of the widget has round corners
     */
    private record Line(ToDoubleFunction<StyleInput> from, ToDoubleFunction<StyleInput> to,
                        ToDoubleFunction<StyleInput> width, boolean roundEnds, boolean insidePanel)
            implements Shape {

        static Line read(Fields fields) {
            return new Line(fields.number("from"), fields.number("to"), fields.numberFrom(0, "width"),
                    fields.has("roundEnds") && fields.flag("roundEnds"),
                    fields.has("insidePanel") && fields.flag("insidePanel"));
        }

        @Override
        public void paint(Graphics2D g, StyleInput input, int degrees, double x, Color color) {
            double start = -from.applyAsDouble(input);
            double end = -to.applyAsDouble(input);
            double thick = width.applyAsDouble(input);
            if (roundEnds) {
                Drawing.line(g, new Line2D.Double(x, start, x, end), color, thick);
            } else {
                g.setColor(color);
                Rectangle2D line = new Rectangle2D.Double(x - thick / 2, Math.min(start, end), thick,
                        Math.abs(end - start));
                if (insidePanel) {
                    PanelEdge.fill(g, line);
                } else {
                    g.fill(line);
                }
            }
        }
    }

    /** A piece of a ring, such as the one between two letters. @param start angle from the mark to its beginning */
    private record Arc(ToDoubleFunction<StyleInput> radius, ToDoubleFunction<StyleInput> start,
                       ToDoubleFunction<StyleInput> sweep, ToDoubleFunction<StyleInput> width, int cap)
            implements Shape {

        static Arc read(Fields fields) {
            return new Arc(fields.numberFrom(0, "radius"), fields.number("start"), fields.number("sweep"),
                    fields.numberFrom(0, "width"),
                    fields.has("round") && fields.flag("round") ? BasicStroke.CAP_ROUND : BasicStroke.CAP_BUTT);
        }

        @Override
        public void paint(Graphics2D g, StyleInput input, int degrees, double x, Color color) {
            Drawing.arc(g, radius.applyAsDouble(input), start.applyAsDouble(input), sweep.applyAsDouble(input),
                    width.applyAsDouble(input), cap, color);
        }
    }

    /**
     * A piece of the ring itself, as in {@link RingSegmentsPart}.
     *
     * @param share filled part of the way to the next mark
     * @param lag   how many degrees the inner end stays behind
     */
    private record Segment(ToDoubleFunction<StyleInput> from, ToDoubleFunction<StyleInput> to,
                           ToDoubleFunction<StyleInput> every, double share, double lag)
            implements Shape {

        static Segment read(Fields fields, ToDoubleFunction<StyleInput> every) {
            return new Segment(fields.number("from"), fields.number("to"), every, fields.opacity("share"),
                    fields.has("lag") ? fields.constant("lag") : 0);
        }

        @Override
        public void paint(Graphics2D g, StyleInput input, int degrees, double angle, Color color) {
            double half = Compass.step(every.applyAsDouble(input)) * share / 2;
            g.setColor(color);
            g.fill(RingSegmentsPart.segment(-half, half, from.applyAsDouble(input), to.applyAsDouble(input), lag));
        }
    }

    /** @param upright whether it is moved around the compass instead of turned with it, which edges of pixels show */
    private record Dot(ToDoubleFunction<StyleInput> place, ToDoubleFunction<StyleInput> size, boolean upright)
            implements Shape {

        static Dot read(Fields fields) {
            return new Dot(fields.number("at"), fields.number("size"),
                    fields.has("upright") && fields.flag("upright"));
        }

        @Override
        public double at(StyleInput input) {
            return place.applyAsDouble(input);
        }

        @Override
        public double halfWidth(StyleInput input, int degrees) {
            return size.applyAsDouble(input) / 2;
        }

        @Override
        public void paint(Graphics2D g, StyleInput input, int degrees, double x, Color color) {
            double s = size.applyAsDouble(input);
            g.setColor(color);
            g.fill(new Ellipse2D.Double(x - s / 2, (upright ? 0 : -at(input)) - s / 2, s, s));
        }
    }

    private enum Show {
        /** N, NE and so on, and degrees for all other angles. */
        NAME,
        DEGREES,
        /** Without the last zero, as on real compass cards. */
        TENS
    }

    /**
     * @param place        distance outwards of the middle of the text
     * @param top          whether it is the one of the upper edge of the capital letters instead
     * @param reservedText what all texts count as when they come to the end of the compass; empty for their own width
     */
    private record Text(ToDoubleFunction<StyleInput> place, boolean top, Typeface font,
                        ToDoubleFunction<StyleInput> size,
                        Show show, boolean upright, String reservedText)
            implements Shape {

        static Text read(Fields fields) {
            return new Text(fields.number("at"), fields.has("top") && fields.flag("top"), Typeface.read(fields),
                    fields.numberFrom(1, "size"),
                    fields.has("show") ? fields.word("show", Show.class) : Show.NAME,
                    fields.has("upright") && fields.flag("upright"),
                    fields.has("reservedText") ? fields.text("reservedText") : "");
        }

        private Lettering lettering(StyleInput input) {
            return font.of(input, size.applyAsDouble(input));
        }

        private String text(int degrees) {
            int angle = Math.floorMod(degrees, 360);
            return switch (show) {
                case NAME -> Compass.name(angle);
                case DEGREES -> String.valueOf(angle);
                case TENS -> String.valueOf(angle / 10);
            };
        }

        @Override
        public double halfWidth(StyleInput input, int degrees) {
            return lettering(input).width(reservedText.isEmpty() ? text(degrees) : reservedText) / 2;
        }

        @Override
        public double at(StyleInput input) {
            return place.applyAsDouble(input) - (top ? lettering(input).capitalHeight() / 2 : 0);
        }

        @Override
        public void paint(Graphics2D g, StyleInput input, int degrees, double x, Color color) {
            lettering(input).drawCentered(g, text(degrees), x, upright ? 0 : -at(input), color);
        }
    }
}
