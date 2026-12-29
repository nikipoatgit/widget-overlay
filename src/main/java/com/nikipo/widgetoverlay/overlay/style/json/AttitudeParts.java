package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.style.AttitudeDrawing;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;

import java.awt.Color;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;

/** What stands in front of a {@link HorizonPart}. All need the settings of the group "attitude". */
final class AttitudeParts {

    private AttitudeParts() {
    }

    /** Lines for pitch angles. Height and range must be those of the horizon. */
    static Part pitchLines(Fields fields) {
        needSettings(fields);
        ToDoubleFunction<StyleInput> height = fields.numberFrom(1, "height");
        ToDoubleFunction<StyleInput> range = fields.numberFrom(1, "range");
        // Both from the middle to one side.
        ToDoubleFunction<StyleInput> length = fields.number("length");
        ToDoubleFunction<StyleInput> gap = fields.numberOr("gap", 0);
        // How far from the middle lines may be.
        ToDoubleFunction<StyleInput> reach = fields.number("reach");
        ToDoubleFunction<StyleInput> numberSize = fields.numberFrom(1, "numberSize");
        Function<StyleInput, Color> color = fields.color("color");
        return (g, input) -> AttitudeDrawing.paintPitchLines(g, input,
                height.applyAsDouble(input) / range.applyAsDouble(input), length.applyAsDouble(input),
                gap.applyAsDouble(input), reach.applyAsDouble(input), numberSize.applyAsDouble(input),
                color.apply(input));
    }

    /** Fixed marks on a circle and a pointer inside it that always shows straight up in the real world. */
    static Part rollScale(Fields fields) {
        needSettings(fields);
        ToDoubleFunction<StyleInput> radius = fields.number("radius");
        int end = (int) fields.constant("end");
        Function<StyleInput, Color> color = fields.color("color");
        Function<StyleInput, Color> pointer = fields.color("pointer");
        return (g, input) -> AttitudeDrawing.paintRollScale(g, input, radius.applyAsDouble(input), end,
                color.apply(input), pointer.apply(input));
    }

    /** The fixed aircraft with bent wings. */
    static Part aircraft(Fields fields) {
        ToDoubleFunction<StyleInput> width = fields.number("width");
        ToDoubleFunction<StyleInput> lineWidth = fields.number("lineWidth");
        Function<StyleInput, Color> color = fields.color("color");
        return (g, input) -> AttitudeDrawing.paintAircraft(g, width.applyAsDouble(input) / 2, color.apply(input),
                lineWidth.applyAsDouble(input));
    }

    static void needSettings(Fields fields) {
        if (!fields.hasSetting(AttitudeDrawing.PITCH_STEP.key())) {
            throw fields.error("needs the settings of the group \"attitude\"");
        }
    }
}
