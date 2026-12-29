package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.style.Drawing;
import com.nikipo.widgetoverlay.overlay.style.Lettering;
import com.nikipo.widgetoverlay.overlay.style.NumberReading;
import com.nikipo.widgetoverlay.overlay.widget.MapPosition;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;

/**
 * Rings around the place of the part at round distances, each with its distance at the top. "radius" is the size of
 * the picture around that place and "meters" the distance that it shows, as in a "map" that follows the aircraft.
 * "count" rings go as far out as they fit into "within". Suits radars and navigation displays.
 */
final class RangeRingsPart implements Part {

    private static final int MOST = 50;

    private final ToDoubleFunction<StyleInput> radius;
    private final ToDoubleFunction<StyleInput> meters;
    private final ToDoubleFunction<StyleInput> within;
    private final ToDoubleFunction<StyleInput> count;
    private final Function<StyleInput, Color> color;
    private final Function<StyleInput, Color> textColor;

    RangeRingsPart(Fields fields) {
        radius = fields.numberFrom(1, "radius");
        meters = fields.numberFrom(1, "meters");
        within = fields.number("within");
        count = fields.numberFrom(0, "count");
        color = fields.color("color");
        textColor = fields.color("textColor");
    }

    @Override
    public void paint(Graphics2D g, StyleInput input) {
        double farthest = within.applyAsDouble(input);
        if (!(input.value() instanceof MapPosition) || farthest <= 0) {
            return;
        }
        double pixelsPerUnit = radius.applyAsDouble(input) / input.units().convert(meters.applyAsDouble(input), "m");
        double rings = Math.min(MOST, count.applyAsDouble(input));
        double step = roundedDown(farthest / pixelsPerUnit / Math.max(1, rings));
        for (int i = 1; i <= rings; i++) {
            double ring = i * step * pixelsPerUnit;
            Drawing.line(g, new Ellipse2D.Double(-ring, -ring, 2 * ring, 2 * ring), color.apply(input), 2);
            String text = NumberReading.format(i * step, step < 1 ? 1 : 0) + " "
                    + input.units().unitFor("m").strip();
            Lettering.label(17).drawCentered(g, text, 0, -ring + 14, textColor.apply(input));
        }
    }

    /** The next lower number of 1, 2, 2.5 or 5 times a power of ten. */
    private static double roundedDown(double value) {
        double power = Math.pow(10, Math.floor(Math.log10(value)));
        double digit = value / power;
        return power * (digit >= 5 ? 5 : digit >= 2.5 && power >= 10 ? 2.5 : digit >= 2 ? 2 : 1);
    }
}
