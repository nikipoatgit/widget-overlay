package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.style.AttitudeReading;
import com.nikipo.widgetoverlay.overlay.style.AttitudeDrawing;
import com.nikipo.widgetoverlay.overlay.widget.Attitude;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;

/**
 * The horizon as an open line on both sides of the middle, for widgets without sky and ground. It ends on an
 * ellipse around the place of the part, or with "strip" at the edges of a rectangle, so nothing cuts it off.
 *
 * <p>"height" and "range" are the scale, as for the pitch lines. "reachX" and "reachY" are half the size of the
 * ellipse or rectangle, "gap" is half the empty space in the middle. With "hold" the line waits at this distance
 * from the middle when the pitch goes further. "balanced" makes both sides look equally long, "hook" bends the
 * inner ends towards the ground, "insideGap" also draws a side that is so short that it ends in the gap, "flat" draws bars without round ends and hooks. "dashes" draws up to "count" whole
 * dashes on each side, sized to end at "to". "away" is a part that points up and is turned to a horizon that is
 * out of view.
 */
final class HorizonLinePart implements Part {

    private static final int MOST_DASHES = 100;

    private record Dashes(ToDoubleFunction<StyleInput> count, ToDoubleFunction<StyleInput> to) {

        static Dashes read(Fields fields) {
            return new Dashes(fields.numberFrom(1, "count"), fields.number("to"));
        }
    }

    private final ToDoubleFunction<StyleInput> height;
    private final ToDoubleFunction<StyleInput> range;
    private final ToDoubleFunction<StyleInput> reachX;
    private final ToDoubleFunction<StyleInput> reachY;
    private final boolean strip;
    private final ToDoubleFunction<StyleInput> gap;
    private final ToDoubleFunction<StyleInput> hold;
    private final boolean balanced;
    private final ToDoubleFunction<StyleInput> hook;
    private final boolean insideGap;
    private final boolean flat;
    private final ToDoubleFunction<StyleInput> lineWidth;
    private final Function<StyleInput, Color> color;
    private final Dashes dashes;
    private final Part away;

    HorizonLinePart(Fields fields) {
        height = fields.numberFrom(1, "height");
        range = fields.numberFrom(1, "range");
        reachX = fields.numberFrom(1, "reachX");
        reachY = fields.numberFrom(1, "reachY");
        strip = fields.has("strip") && fields.flag("strip");
        gap = fields.numberOr("gap", 0);
        hold = fields.has("hold") ? fields.numberFrom(0, "hold") : input -> Double.POSITIVE_INFINITY;
        balanced = fields.has("balanced") && fields.flag("balanced");
        hook = fields.numberOr("hook", 0);
        insideGap = fields.has("insideGap") && fields.flag("insideGap");
        flat = fields.has("flat") && fields.flag("flat");
        lineWidth = fields.numberFrom(0, "lineWidth");
        color = fields.color("color");
        dashes = fields.has("dashes") ? fields.object("dashes", Dashes::read) : null;
        away = fields.has("away") ? fields.object("away", Parts::read) : null;
    }

    @Override
    public void paint(Graphics2D g, StyleInput input) {
        Attitude attitude = AttitudeReading.attitude(input);
        if (attitude == null) {
            return;
        }
        double unitsPerDegree = height.applyAsDouble(input) / range.applyAsDouble(input);
        double farthest = hold.applyAsDouble(input) / unitsPerDegree;
        double pitch = Math.max(-farthest, Math.min(farthest, attitude.pitch()));
        AffineTransform horizon = AttitudeDrawing.horizon(new Attitude(attitude.roll(), pitch), unitsPerDegree);
        double empty = gap.applyAsDouble(input);
        double a = reachX.applyAsDouble(input);
        double b = reachY.applyAsDouble(input);
        double[] ends = strip ? new double[]{stripEnd(horizon, -1, a, b, empty), stripEnd(horizon, 1, a, b, empty)}
                : ellipseEnds(horizon, a, b);
        Graphics2D own = (Graphics2D) g.create();
        if (ends != null) {
            own.transform(horizon);
            own.setColor(color.apply(input));
            boolean whole = empty == 0 && !flat && dashes == null && !balanced && hook.applyAsDouble(input) == 0;
            if (whole) {
                own.setStroke(new BasicStroke((float) lineWidth.applyAsDouble(input), BasicStroke.CAP_ROUND,
                        BasicStroke.JOIN_ROUND));
                own.draw(new Line2D.Double(-ends[0], 0, ends[1], 0));
            }
            for (int side = 0; side < 2 && !whole; side++) {
                double end = balanced ? AttitudeDrawing.balanced(ends[side], ends[1 - side]) : ends[side];
                paintSide(own, input, 2 * side - 1, empty, end);
            }
        } else if (away != null) {
            own.rotate(Math.atan2(horizon.getTranslateX(), -horizon.getTranslateY()));
            away.paint(own, input);
        }
        own.dispose();
    }

    /** @param side -1 for left and 1 for right */
    private void paintSide(Graphics2D g, StyleInput input, int side, double from, double to) {
        double width = lineWidth.applyAsDouble(input);
        if (dashes != null) {
            double count = Math.min(MOST_DASHES, dashes.count.applyAsDouble(input));
            // Gaps are half as long as dashes. At least 40 for all, so that they stay visible.
            double dash = Math.max(40, dashes.to.applyAsDouble(input) - from) / (1.5 * count - 0.5);
            g.setStroke(new BasicStroke((float) width, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
            // Only whole dashes, so none is cut off.
            for (int i = 0; i <= count - 1 && from + (1.5 * i + 1) * dash <= to; i++) {
                double start = from + 1.5 * i * dash;
                g.draw(new Line2D.Double(side * start, 0, side * (start + dash), 0));
            }
            return;
        }
        if (to > from && flat) {
            g.fill(new Rectangle2D.Double(side < 0 ? -to : from, -width / 2, to - from, width));
        } else if (to > from || insideGap) {
            Path2D line = new Path2D.Double();
            line.moveTo(side * to, 0);
            line.lineTo(side * from, 0);
            double bend = hook.applyAsDouble(input);
            if (bend != 0) {
                line.lineTo(side * from, bend);
            }
            g.setStroke(new BasicStroke((float) width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(line);
        }
    }

    /** How far the horizon reaches to the left and right inside an ellipse, or null if it is out of view. */
    private static double[] ellipseEnds(AffineTransform horizon, double a, double b) {
        double x = horizon.getTranslateX() / a;
        double y = horizon.getTranslateY() / b;
        double dx = horizon.getScaleX() / a;
        double dy = horizon.getShearY() / b;
        double square = dx * dx + dy * dy;
        double along = x * dx + y * dy;
        double root = along * along - square * (x * x + y * y - 1);
        return root <= 0 ? null
                : new double[]{(along + Math.sqrt(root)) / square, (-along + Math.sqrt(root)) / square};
    }

    /** How far the horizon reaches on one side without leaving the strip at the top or bottom. */
    private static double stripEnd(AffineTransform horizon, int side, double longest, double room, double gap) {
        double slope = side * horizon.getShearY();
        double start = horizon.getTranslateY();
        if (Math.abs(start + slope * gap) > room) {
            return 0;
        }
        return slope == 0 ? longest : Math.min(longest, (Math.signum(slope) * room - start) / slope);
    }
}
