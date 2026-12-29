package com.nikipo.widgetoverlay.overlay.style.json;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Line2D;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;

import com.nikipo.widgetoverlay.overlay.style.AttitudeDrawing;
import com.nikipo.widgetoverlay.overlay.style.Drawing;
import com.nikipo.widgetoverlay.overlay.style.Lettering;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;
import com.nikipo.widgetoverlay.overlay.widget.Attitude;

/**
 * Pitch lines like those of a pilot's head-up display: solid above the horizon and dashed below, with ends that
 * point to the horizon and signed numbers. "height" and "range" are the scale, as for the horizon. The lines
 * begin at "gap" from the middle and have the "length". They get paler over the last "fade" before "reach", the
 * distance from the middle at which they are gone. Without a value the aircraft counts as level.
 */
final class PitchLadderPart implements Part {

    private static final int DASHES = 3;
    private static final double HOOK = 12;
    private static final double NUMBER_GAP = 16;

    private final ToDoubleFunction<StyleInput> height;
    private final ToDoubleFunction<StyleInput> range;
    private final ToDoubleFunction<StyleInput> gap;
    private final ToDoubleFunction<StyleInput> length;
    private final ToDoubleFunction<StyleInput> reach;
    private final double fade;
    private final Function<StyleInput, String> font;
    private final ToDoubleFunction<StyleInput> numberSize;
    private final Function<StyleInput, Color> color;

    PitchLadderPart(Fields fields) {
        AttitudeParts.needSettings(fields);
        height = fields.numberFrom(1, "height");
        range = fields.numberFrom(1, "range");
        gap = fields.number("gap");
        length = fields.number("length");
        reach = fields.number("reach");
        fade = Math.max(1, fields.constant("fade"));
        font = fields.choice("font", Fields.FONTS);
        numberSize = fields.numberFrom(1, "numberSize");
        color = fields.color("color");
    }

    @Override
    public void paint(Graphics2D g, StyleInput input) {
        Attitude attitude = AttitudeDrawing.attitude(input);
        double unitsPerDegree = height.applyAsDouble(input) / range.applyAsDouble(input);
        g.transform(AttitudeDrawing.horizon(attitude, unitsPerDegree));
        int step = input.get(AttitudeDrawing.PITCH_STEP).intValue();
        for (int pitch = step; pitch <= 90; pitch += step) {
            for (int angle : new int[]{pitch, -pitch}) {
                double distance = Math.abs(angle - attitude.pitch()) * unitsPerDegree;
                double strength = Math.min(1, (reach.applyAsDouble(input) - distance) / fade);
                if (strength > 0) {
                    paintLines(g, input, angle, -angle * unitsPerDegree,
                            Drawing.faded(color.apply(input), strength));
                }
            }
        }
    }

    /** The lines for one angle on both sides. */
    private void paintLines(Graphics2D g, StyleInput input, int angle, double y, Color ink) {
        double width = input.get(AttitudeDrawing.LINE_WIDTH);
        double inner = gap.applyAsDouble(input);
        double outer = inner + length.applyAsDouble(input);
        Lettering lettering = Lettering.of(font.apply(input), numberSize.applyAsDouble(input));
        for (int side : new int[]{-1, 1}) {
            if (angle > 0) {
                Drawing.line(g, new Line2D.Double(side * inner, y, side * outer, y), ink, width);
            } else {
                paintDashes(g, side, inner, outer, y, ink, width);
            }
            Drawing.line(g, new Line2D.Double(side * outer, y, side * outer, y + Math.signum(angle) * HOOK), ink,
                    width);
            if (input.get(AttitudeDrawing.PITCH_NUMBERS)) {
                lettering.drawCentered(g, String.valueOf(angle),
                        side * (outer + NUMBER_GAP + lettering.width("-00") / 2), y, ink);
            }
        }
    }

    private static void paintDashes(Graphics2D g, int side, double from, double to, double y, Color ink,
                                    double width) {
        // Gaps are half as long as dashes.
        double dash = (to - from) / (1.5 * DASHES - 0.5);
        g.setColor(ink);
        g.setStroke(new BasicStroke((float) width, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
        for (int i = 0; i < DASHES; i++) {
            double start = side * (from + 1.5 * i * dash);
            g.draw(new Line2D.Double(start, y, start + side * dash, y));
        }
    }
}
