package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.style.Drawing;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;
import com.nikipo.widgetoverlay.overlay.widget.WidgetStyle.Size;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.util.List;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;
import java.util.function.ToIntFunction;
import java.util.stream.IntStream;

/**
 * Fixed marks at equal distances on both sides of a middle one, for scales of angles that are the same in every
 * widget. Scales that follow the limits of a value have parts of their own.
 */
final class MarksPart {

    private static final int MOST = 200;

    private MarksPart() {
    }

    /** @param main whether it is one of the longer marks */
    private record Mark(double angle, boolean main) {
    }

    /** Every so many degrees on both sides of the middle, up to the end. */
    private static Function<StyleInput, List<Mark>> fromMiddle(Fields fields, double middle, int mainEvery) {
        ToDoubleFunction<StyleInput> every = fields.numberFrom(0.01, "every");
        ToDoubleFunction<StyleInput> end = fields.numberFrom(0, "end");
        return input -> {
            double step = every.applyAsDouble(input);
            int count = (int) Math.min(MOST, end.applyAsDouble(input) / step + 0.001);
            return IntStream.rangeClosed(-count, count)
                    .mapToObj(i -> new Mark(middle + i * step, i % mainEvery == 0)).toList();
        };
    }

    /** At equal parts of an arc, with a mark at both of its ends. */
    private static Function<StyleInput, List<Mark>> alongArc(Fields fields, double middle, int mainEvery) {
        ToIntFunction<StyleInput> divisions = fields.count("divisions", MOST);
        ToDoubleFunction<StyleInput> sweep = fields.number("sweep");
        return input -> {
            int parts = divisions.applyAsInt(input);
            double length = sweep.applyAsDouble(input);
            return IntStream.rangeClosed(0, parts)
                    .mapToObj(i -> new Mark(middle - length / 2 + length * i / parts, i % mainEvery == 0)).toList();
        };
    }

    private static Part dotsAround(Fields fields) {
        // None at all is allowed.
        ToDoubleFunction<StyleInput> count = fields.numberFrom(0, "count");
        ToDoubleFunction<StyleInput> radius = fields.number("radius");
        ToDoubleFunction<StyleInput> size = fields.numberFrom(0, "dot");
        Function<StyleInput, Color> color = fields.color("color");
        ToDoubleFunction<StyleInput> angle = fields.has("by") ? Angle.read(fields, "by") : input -> 0;
        double times = fields.has("times") ? fields.constant("times") : 1;
        // Spread over an arc whose middle is at the top, with dots at both ends, instead of all around.
        ToDoubleFunction<StyleInput> sweep = fields.has("sweep") ? fields.number("sweep") : null;
        // The colour of the dots up to the value.
        Function<StyleInput, Color> lit = fields.has("lit") ? fields.color("lit") : null;
        ValueRange range = lit == null ? null : ValueRange.read(fields);
        return (g, input) -> {
            double turn = Double.isFinite(angle.applyAsDouble(input)) ? angle.applyAsDouble(input) * times : 0;
            int dots = (int) Math.min(MOST, count.applyAsDouble(input));
            double first = sweep == null ? turn : turn - sweep.applyAsDouble(input) / 2;
            double way = sweep == null ? 360 : sweep.applyAsDouble(input);
            double parts = sweep == null ? dots : Math.max(1, dots - 1.0);
            for (int i = 0; i < dots; i++) {
                boolean reached = lit != null && range.known(input) && i / parts <= range.end(input);
                g.setColor((reached ? lit : color).apply(input));
                paintDot(g, first + way * i / parts, radius.applyAsDouble(input), size.applyAsDouble(input));
            }
        };
    }

    private static void paintDot(Graphics2D g, double degrees, double radius, double size) {
        double angle = Math.toRadians(degrees);
        g.fill(new Ellipse2D.Double(Math.sin(angle) * radius - size / 2, -Math.cos(angle) * radius - size / 2,
                size, size));
    }

    /**
     * Marks on a circle around the place of the part, every "every" degrees up to "end" on both sides of the
     * angle "around", where 0 is up. They are dots of the size "dot", or lines of the "width" that go inwards by
     * "length". Each "mainEvery"-th, counted from the middle, has the "mainLength". With "divisions" and "sweep"
     * instead of "every" and "end", they divide an arc of that length evenly, as on a gauge. With "count",
     * so many dots stand all around instead, which turn with the angle "by" times "times", like a compass card.
     */
    static Part onCircle(Fields fields) {
        if (fields.has("count")) {
            return dotsAround(fields);
        }
        double middle = fields.has("around") ? fields.constant("around") : 0;
        int mainEvery = fields.has("mainEvery") ? (int) Math.max(1, fields.constant("mainEvery")) : 1;
        Function<StyleInput, List<Mark>> marks = fields.has("divisions") ? alongArc(fields, middle, mainEvery)
                : fromMiddle(fields, middle, mainEvery);
        ToDoubleFunction<StyleInput> radius = fields.number("radius");
        Function<StyleInput, Color> color = fields.color("color");
        if (fields.has("dot")) {
            ToDoubleFunction<StyleInput> size = fields.numberFrom(0, "dot");
            return (g, input) -> {
                g.setColor(color.apply(input));
                for (Mark mark : marks.apply(input)) {
                    paintDot(g, mark.angle, radius.applyAsDouble(input), size.applyAsDouble(input));
                }
            };
        }
        ToDoubleFunction<StyleInput> width = fields.numberFrom(0, "width");
        ToDoubleFunction<StyleInput> length = fields.number("length");
        ToDoubleFunction<StyleInput> mainLength = fields.has("mainLength") ? fields.number("mainLength") : length;
        return (g, input) -> {
            double outer = radius.applyAsDouble(input);
            for (Mark mark : marks.apply(input)) {
                Drawing.tick(g, mark.angle, outer,
                        outer - (mark.main ? mainLength : length).applyAsDouble(input),
                        width.applyAsDouble(input), color.apply(input));
            }
        };
    }

    /**
     * Marks along a straight scale for an angle, level or "upright", with zero in the middle. The whole length is
     * "range" degrees, as for the pitch lines, and there is one mark for "every" so many degrees. "size" is the
     * length of a mark, "middleSize" that of the one at zero. They are centred on the scale, or with "oneSided"
     * lines with round ends that begin there. Without "length" the scale is as long as the room. Suits scales for
     * bank and pitch.
     */
    static Part straight(Fields fields) {
        return new StraightMarks(fields);
    }

    private static final class StraightMarks implements Part {

        private final boolean upright;
        private final ToDoubleFunction<StyleInput> length;
        private final ToDoubleFunction<StyleInput> range;
        private final ToDoubleFunction<StyleInput> every;
        private final ToDoubleFunction<StyleInput> size;
        private final ToDoubleFunction<StyleInput> middleSize;
        private final boolean oneSided;
        private final ToDoubleFunction<StyleInput> width;
        private final Function<StyleInput, Color> color;

        StraightMarks(Fields fields) {
            upright = fields.has("upright") && fields.flag("upright");
            length = fields.numberOr("length", Double.NaN);
            range = fields.numberFrom(1, "range");
            every = fields.numberFrom(0.01, "every");
            size = fields.number("size");
            middleSize = fields.has("middleSize") ? fields.number("middleSize") : size;
            oneSided = fields.has("oneSided") && fields.flag("oneSided");
            width = fields.numberFrom(0, "width");
            color = fields.color("color");
        }

        @Override
        public Size size(StyleInput input) {
            return size(input, UNLIMITED);
        }

        @Override
        public Size size(StyleInput input, Size room) {
            double known = length.applyAsDouble(input);
            double offered = upright ? room.height() : room.width();
            double whole = !Double.isNaN(known) ? known : Double.isFinite(offered) ? offered : 0;
            return upright ? new Size(0, whole) : new Size(whole, 0);
        }

        @Override
        public void paint(Graphics2D g, StyleInput input) {
            paint(g, input, UNLIMITED);
        }

        @Override
        public void paint(Graphics2D g, StyleInput input, Size room) {
            Size all = size(input, room);
            double whole = upright ? all.height() : all.width();
            double degrees = range.applyAsDouble(input);
            double step = every.applyAsDouble(input);
            int count = (int) Math.min(MOST, degrees / 2 / step + 0.001);
            double thick = width.applyAsDouble(input);
            Color ink = color.apply(input);
            for (int i = -count; i <= count; i++) {
                double place = whole / 2 + i * step * whole / degrees;
                double across = (i == 0 ? middleSize : size).applyAsDouble(input);
                if (oneSided) {
                    Drawing.line(g, upright ? new Line2D.Double(0, place, across, place)
                            : new Line2D.Double(place, 0, place, across), ink, thick);
                } else {
                    g.setColor(ink);
                    g.fill(upright ? new Rectangle2D.Double(-across / 2, place - thick / 2, across, thick)
                            : new Rectangle2D.Double(place - thick / 2, -across / 2, thick, across));
                }
            }
        }
    }
}
