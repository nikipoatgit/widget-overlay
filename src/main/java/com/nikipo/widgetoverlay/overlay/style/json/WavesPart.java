package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.style.Drawing;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;
import java.util.function.ToIntFunction;

/**
 * A dot and arcs that spread upwards from it like radio waves, for the strength of a signal. "count" arcs light up
 * with "color" to the value, and the others have the colour "track". "radius" is that of the largest arc, "sweep"
 * its length in degrees and "width" the thickness of the lines. The dot is at the place of the part.
 */
final class WavesPart implements Part {

    private static final int MOST = 30;

    private final ValueRange range;
    private final ToIntFunction<StyleInput> count;
    private final ToDoubleFunction<StyleInput> radius;
    private final ToDoubleFunction<StyleInput> sweep;
    private final ToDoubleFunction<StyleInput> width;
    private final Function<StyleInput, Color> color;
    private final Function<StyleInput, Color> track;

    WavesPart(Fields fields) {
        range = ValueRange.read(fields);
        count = fields.count("count", MOST);
        radius = fields.numberFrom(0, "radius");
        sweep = fields.number("sweep");
        width = fields.numberFrom(0, "width");
        color = fields.color("color");
        track = fields.color("track");
    }

    @Override
    public void paint(Graphics2D g, StyleInput input) {
        int waves = count.applyAsInt(input);
        int lit = (int) Math.ceil(range.end(input) * waves);
        double thickness = width.applyAsDouble(input);
        double spread = sweep.applyAsDouble(input);
        Color bright = color.apply(input);
        Color dark = track.apply(input);
        g.setColor(range.known(input) ? bright : dark);
        g.fill(new Ellipse2D.Double(-thickness / 2, -thickness / 2, thickness, thickness));
        for (int i = 1; i <= waves; i++) {
            Drawing.arc(g, radius.applyAsDouble(input) * i / waves, -spread / 2, spread, thickness,
                    BasicStroke.CAP_ROUND, i <= lit ? bright : dark);
        }
    }
}
