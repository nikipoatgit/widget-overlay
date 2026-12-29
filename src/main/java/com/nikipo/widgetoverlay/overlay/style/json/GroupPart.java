package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.widget.StyleInput;
import com.nikipo.widgetoverlay.overlay.widget.WidgetStyle.Size;

import java.awt.Graphics2D;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

/**
 * Parts at fixed places. It can be mirrored as a whole, in which text stays readable, or drawn larger or smaller
 * with "scale", such as a companion of a main dial.
 */
final class GroupPart implements Part {

    private final ToDoubleFunction<StyleInput> width;
    private final ToDoubleFunction<StyleInput> height;
    private final Predicate<StyleInput> mirrored;
    private final double scale;
    private final List<Placed> parts;

    /** @param align which point of the part lies at x: 0 its left edge, 1 its right edge; vertical does it for y */
    private record Placed(Part part, Predicate<StyleInput> when, ToDoubleFunction<StyleInput> x,
                          ToDoubleFunction<StyleInput> y, Function<StyleInput, Double> align,
                          Function<StyleInput, Double> vertical) {
    }

    GroupPart(Fields fields) {
        width = fields.numberOr("width", 0);
        height = fields.numberOr("height", 0);
        mirrored = fields.has("mirrored") ? fields.condition("mirrored") : input -> false;
        scale = fields.has("scale") ? fields.constant("scale") : 1;
        parts = fields.list("parts", part -> new Placed(Parts.read(part), part.condition("when"),
                part.numberOr("x", 0), part.numberOr("y", 0), Parts.align(part),
                part.has("middle") && part.flag("middle") ? input -> 0.5 : Parts.vertical(part)));
    }

    @Override
    public Size size(StyleInput input) {
        return new Size(scale * width.applyAsDouble(input), scale * height.applyAsDouble(input));
    }

    @Override
    public void paint(Graphics2D g, StyleInput input) {
        g.scale(scale, scale);
        if (mirrored.test(input)) {
            g.translate(width.applyAsDouble(input), 0);
            g.scale(-1, 1);
        }
        for (Placed placed : parts) {
            if (placed.when.test(input)) {
                Size size = placed.part.size(input);
                Graphics2D own = (Graphics2D) g.create();
                own.translate(placed.x.applyAsDouble(input) - size.width() * placed.align.apply(input),
                        placed.y.applyAsDouble(input) - size.height() * placed.vertical.apply(input));
                placed.part.paint(own, input);
                own.dispose();
            }
        }
    }
}
