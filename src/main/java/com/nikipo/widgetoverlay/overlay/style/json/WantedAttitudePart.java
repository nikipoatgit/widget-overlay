package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.style.AttitudeDrawing;
import com.nikipo.widgetoverlay.overlay.style.AttitudeReading;
import com.nikipo.widgetoverlay.overlay.style.Drawing;
import com.nikipo.widgetoverlay.overlay.style.Subject;
import com.nikipo.widgetoverlay.overlay.widget.Attitude;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;

/**
 * Where the aircraft symbol should be: the wanted attitude seen from the present one, around the place of the part,
 * which must be the middle of the horizon. The mark lies on the symbol when the wanted attitude is reached, and
 * above it when the nose should go up. Nothing without a value or a wanted attitude.
 *
 * <ul>
 * <li>"height" and "range": the same as those of the horizon, its height and the degrees of pitch over it</li>
 * <li>"width": of the mark</li>
 * <li>"reach": how far from the middle the mark may move</li>
 * <li>"lineWidth" and "color": of the mark</li>
 * </ul>
 */
final class WantedAttitudePart implements Part {

    private final ToDoubleFunction<StyleInput> height;
    private final ToDoubleFunction<StyleInput> range;
    private final ToDoubleFunction<StyleInput> width;
    private final ToDoubleFunction<StyleInput> reach;
    private final ToDoubleFunction<StyleInput> lineWidth;
    private final Function<StyleInput, Color> color;

    WantedAttitudePart(Fields fields) {
        if (fields.kind() != Subject.Kind.ATTITUDE) {
            throw fields.error("needs roll and pitch, which " + fields.kind() + " does not have");
        }
        height = fields.numberFrom(1, "height");
        range = fields.numberFrom(1, "range");
        width = fields.numberFrom(1, "width");
        reach = fields.numberFrom(0, "reach");
        lineWidth = fields.numberFrom(0, "lineWidth");
        color = fields.color("color");
    }

    @Override
    public void paint(Graphics2D g, StyleInput input) {
        Attitude attitude = AttitudeReading.attitude(input);
        if (attitude == null || !attitude.hasWanted()) {
            return;
        }
        double unitsPerDegree = height.applyAsDouble(input) / range.applyAsDouble(input);
        Point2D place = AttitudeDrawing.horizon(attitude, unitsPerDegree).transform(
                new Point2D.Double(0, -attitude.wantedPitch() * unitsPerDegree), null);
        double shrink = Math.min(1, reach.applyAsDouble(input) / Math.max(1, place.distance(0, 0)));
        double half = width.applyAsDouble(input) / 2;
        g.translate(place.getX() * shrink, place.getY() * shrink);
        g.rotate(Math.toRadians(attitude.wantedRoll() - attitude.roll()));
        Drawing.line(g, new Line2D.Double(-half, 0, half, 0), color.apply(input), lineWidth.applyAsDouble(input));
    }
}
