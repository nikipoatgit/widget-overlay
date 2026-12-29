package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.style.Drawing;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import java.util.function.ToIntFunction;

/**
 * Segments on a ring or a part of one, around the place of the part. They light up to the value, see
 * {@link ValueRange}, or "near" a direction. Without "track" all of them are lit. It suits rev counters, fuel
 * gauges, lean angles and wind rings; {@link SegmentsPart} is the straight kind.
 *
 * <p>"start" and "sweep" are angles; 0 is up and 90 is right. "radius" is the outer edge and "width" the size
 * inwards. "share" is the filled part of the way from segment to segment, and "offset" the part before it.
 * "lag" is how many degrees the inner end stays behind, which slants the segments. "first", "rising" and "growth"
 * let the width grow like in {@link SegmentsPart}, and "zone" is a {@link LimitZone}.
 */
final class RingSegmentsPart implements Part {

    private static final int MOST = 200;

    private final ToDoubleFunction<StyleInput> radius;
    private final ToDoubleFunction<StyleInput> width;
    private final ToIntFunction<StyleInput> count;
    private final double start;
    private final double sweep;
    private final double share;
    private final double offset;
    private final double lag;
    private final ToDoubleFunction<StyleInput> openTop;
    private final double first;
    private final Predicate<StyleInput> rising;
    private final Growth growth;
    private final BiFunction<StyleInput, Double, Color> color;
    private final Function<StyleInput, Color> track;
    private final LimitZone zone;
    private final double near;
    private final ToDoubleFunction<StyleInput> direction;
    private final ValueRange range;
    private final double withoutValue;
    private final Predicate<StyleInput> known;

    RingSegmentsPart(Fields fields) {
        radius = fields.number("radius");
        width = fields.number("width");
        count = fields.count("count", MOST);
        start = fields.constant("start");
        sweep = fields.constant("sweep");
        share = fields.opacity("share");
        offset = fields.has("offset") ? fields.constant("offset") : 0;
        lag = fields.has("lag") ? fields.constant("lag") : 0;
        // Degrees on each side of the top without segments, for a letter that stands there.
        openTop = fields.numberOr("openTop", 0);
        first = fields.has("first") ? fields.opacity("first") : 1;
        rising = fields.condition("rising");
        growth = fields.has("growth") ? fields.word("growth", Growth.class) : Growth.TO_LAST;
        // With "levels", every segment has the colour that a value at its place would have.
        color = fields.has("levels") && fields.flag("levels") ? fields.levelColors() : plain(fields.color("color"));
        track = fields.has("track") ? fields.color("track") : null;
        zone = fields.has("zone") ? fields.object("zone", LimitZone::read) : null;
        // Degrees on each side of the direction "by" that are lit instead of all up to the value.
        near = fields.has("near") ? fields.constant("near") : Double.NaN;
        direction = fields.has("near") ? Angle.read(fields, "by") : null;
        range = track != null && direction == null || growth == Growth.FROM_ZERO ? ValueRange.read(fields) : null;
        // Opacity of the whole ring while there is no value.
        withoutValue = fields.has("withoutValue") ? fields.opacity("withoutValue") : 1;
        known = ValueTest.KNOWN.of(fields.subject());
    }

    private static BiFunction<StyleInput, Double, Color> plain(Function<StyleInput, Color> color) {
        return (input, place) -> color.apply(input);
    }

    @Override
    public void paint(Graphics2D g, StyleInput input) {
        int segments = count.applyAsInt(input);
        double step = sweep / segments;
        double outer = radius.applyAsDouble(input);
        double lowest = rising.test(input) ? first : 1;
        double open = openTop.applyAsDouble(input);
        double opacity = known.test(input) ? 1 : withoutValue;
        for (int i = 0; i < segments; i++) {
            double from = start + (i + offset) * step;
            double to = from + step * share;
            if (open > 0 && Math.abs(Math.IEEEremainder((from + to) / 2, 360)) <= open) {
                continue;
            }
            double grown = lowest == 1 ? 1 : growth.of(i, segments, range, input);
            double size = width.applyAsDouble(input) * (lowest + (1 - lowest) * grown);
            g.setColor(Drawing.faded(color(input, i, segments, (from + to) / 2), opacity));
            g.fill(segment(from, to, outer - size, outer, lag));
        }
    }

    private Color color(StyleInput input, int index, int segments, double angle) {
        boolean limit = zone != null && zone.contains(input, index, segments);
        Color lit = limit ? zone.lit(input) : color.apply(input, (index + 0.5) / segments);
        if (track == null) {
            return lit;
        }
        Color unlit = limit ? zone.unlit(input) : track.apply(input);
        return Drawing.mix(unlit, lit, direction == null ? range.part(input, index, segments)
                : Math.abs(Math.IEEEremainder(angle - direction.applyAsDouble(input), 360)) < near ? 1 : 0);
    }

    /** One segment with straight edges between two angles. */
    static Path2D segment(double from, double to, double inner, double outer, double lag) {
        Path2D shape = new Path2D.Double();
        shape.moveTo(x(from, outer), y(from, outer));
        shape.lineTo(x(to, outer), y(to, outer));
        shape.lineTo(x(to - lag, inner), y(to - lag, inner));
        shape.lineTo(x(from - lag, inner), y(from - lag, inner));
        shape.closePath();
        return shape;
    }

    /** Where an angle like on a compass lies at a distance from the middle. */
    static double x(double angle, double distance) {
        return Math.sin(Math.toRadians(angle)) * distance;
    }

    static double y(double angle, double distance) {
        return -Math.cos(Math.toRadians(angle)) * distance;
    }
}
