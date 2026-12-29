package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.style.Compass;
import com.nikipo.widgetoverlay.overlay.style.Drawing;
import com.nikipo.widgetoverlay.overlay.style.NumberReading;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;
import com.nikipo.widgetoverlay.overlay.widget.WidgetStyle.Size;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

/** Compasses made of {@link CompassMark}s. */
final class CompassParts {

    /** All angles between marks are multiples of it, see {@link com.nikipo.widgetoverlay.overlay.style.Compass#step}. */
    private static final int LEAST_STEP = 5;

    private CompassParts() {
    }

    /** A round compass, or a part of one, around the place of the part. */
    static Part rose(Fields fields) {
        // -1 turns the compass against the value, so the value is at the top; 0 leaves north there.
        double turn = fields.constant("turn");
        ToDoubleFunction<StyleInput> value = fields.has("by") || turn != 0 ? Angle.read(fields, "by")
                : input -> 0;
        // Whether it turns at the moment. North is at the top while it does not.
        Predicate<StyleInput> turns = fields.condition("turns");
        // Degrees on the picture for each degree of the compass.
        double stretch = fields.has("stretch") ? fields.constant("stretch") : 1;
        // Or how many degrees of the compass are visible between both ends.
        ToDoubleFunction<StyleInput> visible = fields.has("visible") ? fields.numberFrom(1, "visible") : null;
        // The angle on each side of the top where the compass ends.
        ToDoubleFunction<StyleInput> end = fields.numberOr("end", 180);
        double withoutValue = fields.has("withoutValue") ? fields.opacity("withoutValue") : 1;
        Predicate<StyleInput> known = ValueTest.KNOWN.of(fields.subject());
        // Draws one angle after the other instead of one kind of mark after the other, for marks that overlap.
        int part = fields.has("byAngle") && fields.flag("byAngle") ? LEAST_STEP : 360;
        List<CompassMark> marks = fields.list("marks", CompassMark::read);
        return (g, input) -> {
            double angle = value.applyAsDouble(input);
            double top = Double.isFinite(angle) && turns.test(input) ? turn * angle : 0;
            double last = end.applyAsDouble(input);
            double strength = known.test(input) ? 1 : withoutValue;
            double scale = visible == null ? stretch : 2 * last / visible.applyAsDouble(input);
            for (int from = 0; from < 360; from += part) {
                for (CompassMark mark : marks) {
                    if (mark.when().test(input)) {
                        paintAround(g, input, mark, from, from + part, top, scale, last, strength);
                    }
                }
            }
        };
    }

    private static void paintAround(Graphics2D g, StyleInput input, CompassMark mark, int from, int to, double top,
                                    double stretch, double end, double strength) {
        int step = mark.step(input);
        for (int degrees = (from + step - 1) / step * step; degrees < to; degrees += step) {
            double angle = end >= 180 && stretch == 1 ? degrees + top
                    : Math.IEEEremainder(degrees + top, 360) * stretch;
            if (!mark.isAt(degrees, input) || end < 180 && Math.abs(angle) > end) {
                continue;
            }
            Graphics2D own = (Graphics2D) g.create();
            if (mark.shape().upright()) {
                double radius = mark.shape().at(input);
                own.translate(Math.sin(Math.toRadians(angle)) * radius, -Math.cos(Math.toRadians(angle)) * radius);
            } else {
                own.rotate(Math.toRadians(angle));
            }
            mark.paint(own, input, degrees, 0, angle, end, strength);
            own.dispose();
        }
    }

    /** A straight compass that slides with the value, which is always at the place of the part. */
    static Part strip(Fields fields) {
        NumberReading reading = fields.numberReading();
        if (!reading.direction()) {
            throw fields.error("needs a direction, which " + fields.kind() + " is not");
        }
        // Left out, it is the room that the box around it offers, with the part in the middle.
        ToDoubleFunction<StyleInput> width = fields.has("width") ? fields.numberFrom(1, "width") : null;
        // Visible degrees.
        ToDoubleFunction<StyleInput> range = fields.numberFrom(1, "range");
        // The angle between main marks, which grows when they would be closer than "leastDistance".
        ToDoubleFunction<StyleInput> mainEvery = fields.numberOr("mainEvery", 360);
        ToDoubleFunction<StyleInput> leastDistance = fields.numberOr("leastDistance", 0);
        // How strong the marks around north are without a value. 0 hides them.
        double withoutValue = fields.has("withoutValue") ? fields.opacity("withoutValue") : 0;
        List<CompassMark> marks = fields.list("marks", CompassMark::read);
        Thread thread = fields.has("thread") ? fields.object("thread", Thread::read) : null;
        return new Part() {
            @Override
            public void paint(Graphics2D g, StyleInput input) {
                paint(g, input, UNLIMITED);
            }

            @Override
            public void paint(Graphics2D g, StyleInput input, Size room) {
                double angle = reading.value(input);
                boolean known = Double.isFinite(angle);
                if (!known && withoutValue == 0 || width == null && !Double.isFinite(room.width())) {
                    return;
                }
                double middle = known ? angle : 0;
                double half = (width == null ? room.width() : width.applyAsDouble(input)) / 2;
                double visible = Math.min(360, range.applyAsDouble(input)) / 2;
                // Room that texts take on the line between them, by place.
                SortedMap<Double, Double> texts = new TreeMap<>();
                int mainStep = Compass.step(mainEvery.applyAsDouble(input),
                        Math.min(360, leastDistance.applyAsDouble(input) / half * visible));
                // One angle after the other, because names that are close together overlap.
                for (int degrees = (int) Math.ceil((middle - visible) / LEAST_STEP) * LEAST_STEP; degrees <= middle
                        + visible; degrees += LEAST_STEP) {
                    double x = (degrees - middle) / visible * half;
                    for (CompassMark mark : marks) {
                        if (degrees % mark.step(input) == 0 && mark.isAt(degrees, input) && mark.when().test(input)
                                && (mark.main() == null || mark.main() == (degrees % mainStep == 0))) {
                            mark.paint(g, input, degrees, x, x, half, known ? 1 : withoutValue);
                            double halfWidth = thread == null ? 0 : mark.shape().halfWidth(input, degrees);
                            if (halfWidth > 0) {
                                texts.merge(x, halfWidth, Math::max);
                            }
                        }
                    }
                }
                if (thread != null) {
                    thread.paint(g, input, half, texts);
                }
            }
        };
    }

    /**
     * A level line on which the texts of a strip are threaded.
     *
     * @param gap      between the line and a text
     * @param fadeEnds part of the strip at each end on which the line disappears
     */
    private record Thread(ToDoubleFunction<StyleInput> width, double gap, double fadeEnds,
                          Function<StyleInput, Color> color) {

        static Thread read(Fields fields) {
            return new Thread(fields.numberFrom(0, "width"), fields.constant("gap"), fields.fadeEnds(),
                    fields.color("color"));
        }

        void paint(Graphics2D g, StyleInput input, double half, SortedMap<Double, Double> texts) {
            g.setPaint(Drawing.fadingEnds(color.apply(input), -half, half, fadeEnds));
            double start = -half;
            for (Map.Entry<Double, Double> text : texts.entrySet()) {
                double room = text.getValue() + gap;
                paint(g, input, start, text.getKey() - room);
                start = text.getKey() + room;
            }
            paint(g, input, start, half);
        }

        private void paint(Graphics2D g, StyleInput input, double from, double to) {
            double thick = width.applyAsDouble(input);
            if (to > from) {
                g.fill(new Rectangle2D.Double(from, -thick / 2, to - from, thick));
            }
        }
    }
}
