package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.style.Drawing;
import com.nikipo.widgetoverlay.overlay.style.Subject;
import com.nikipo.widgetoverlay.overlay.widget.Sticks;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

/**
 * Moves its content to where the user holds one stick, around the place of the part. Nothing without a value.
 *
 * <ul>
 * <li>"side": "Left" or "Right", the stick, or a choice setting with these options</li>
 * <li>"mode": "Mode 1" to "Mode 4", what the sticks control, or a choice setting with these options</li>
 * <li>"reach": how far the content moves to each side at full deflection</li>
 * <li>"line": optional, an object with "width" and "color" for a line from the middle to the content. With
 * "alongAxes" there are two instead, which show both directions on their own. It may have a "when".</li>
 * <li>"content": the part that moves</li>
 * </ul>
 */
final class StickPart implements Part {

    private static final List<String> MODES = List.of("Mode 1", "Mode 2", "Mode 3", "Mode 4");

    private final Function<StyleInput, String> side;
    private final Function<StyleInput, String> mode;
    private final ToDoubleFunction<StyleInput> reach;
    private final Line line;
    private final Part content;

    private record Line(Predicate<StyleInput> when, ToDoubleFunction<StyleInput> width,
                        Function<StyleInput, Color> color, boolean alongAxes) {

        static Line read(Fields fields) {
            return new Line(fields.condition("when"), fields.numberFrom(0, "width"), fields.color("color"),
                    fields.has("alongAxes") && fields.flag("alongAxes"));
        }

        void paint(Graphics2D g, StyleInput input, double x, double y) {
            Path2D path = new Path2D.Double();
            if (alongAxes) {
                path.append(new Line2D.Double(0, 0, x, 0), false);
                path.append(new Line2D.Double(0, 0, 0, y), false);
            } else {
                path.append(new Line2D.Double(0, 0, x, y), false);
            }
            Drawing.line(g, path, color.apply(input), width.applyAsDouble(input));
        }
    }

    StickPart(Fields fields) {
        if (fields.kind() != Subject.Kind.STICKS) {
            throw fields.error("needs sticks, which " + fields.kind() + " does not have");
        }
        side = fields.choice("side", List.of("Left", "Right"));
        mode = fields.choice("mode", MODES);
        reach = fields.numberFrom(0, "reach");
        line = fields.has("line") ? fields.object("line", Line::read) : null;
        content = fields.object("content", Parts::read);
    }

    @Override
    public void paint(Graphics2D g, StyleInput input) {
        if (!(input.value() instanceof Sticks sticks)) {
            return;
        }
        boolean left = side.apply(input).equals("Left");
        int number = MODES.indexOf(mode.apply(input)) + 1;
        // Roll is on the right in modes 1 and 2, and pitch in modes 2 and 4. Yaw and throttle are on the others.
        double across = left == number > 2 ? sticks.roll() : sticks.yaw();
        // The stick is pulled down to raise the nose.
        double down = left == (number % 2 != 0) ? sticks.pitch() : -sticks.throttle();
        if (!Double.isFinite(across) || !Double.isFinite(down)) {
            return;
        }
        double x = across * reach.applyAsDouble(input);
        double y = down * reach.applyAsDouble(input);
        if (line != null && line.when.test(input)) {
            line.paint(g, input, x, y);
        }
        g.translate(x, y);
        content.paint(g, input);
    }
}
