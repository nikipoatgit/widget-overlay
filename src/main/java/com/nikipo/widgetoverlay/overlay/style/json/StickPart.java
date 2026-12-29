package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.style.Subject;
import com.nikipo.widgetoverlay.overlay.widget.Sticks;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;

import java.awt.Graphics2D;
import java.util.List;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;

/**
 * Moves its content to where the user holds one stick, around the place of the part. Nothing without a value.
 *
 * <ul>
 * <li>"side": "Left" or "Right", the stick, or a choice setting with these options</li>
 * <li>"mode": "Mode 1" to "Mode 4", what the sticks control, or a choice setting with these options</li>
 * <li>"reach": how far the content moves to each side at full deflection</li>
 * <li>"content": the part that moves</li>
 * </ul>
 */
final class StickPart implements Part {

    private static final List<String> MODES = List.of("Mode 1", "Mode 2", "Mode 3", "Mode 4");

    private final Function<StyleInput, String> side;
    private final Function<StyleInput, String> mode;
    private final ToDoubleFunction<StyleInput> reach;
    private final Part content;

    StickPart(Fields fields) {
        if (fields.kind() != Subject.Kind.STICKS) {
            throw fields.error("needs sticks, which " + fields.kind() + " does not have");
        }
        side = fields.choice("side", List.of("Left", "Right"));
        mode = fields.choice("mode", MODES);
        reach = fields.numberFrom(0, "reach");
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
        g.translate(across * reach.applyAsDouble(input), down * reach.applyAsDouble(input));
        content.paint(g, input);
    }
}
