package com.nikipo.ardupilotoverlay.overlay.style;

import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.util.List;

/** Lets the user correct one number: value * multiplier + offset. */
public record Adjustment(NumberProperty multiplier, NumberProperty offset) {

    /** @param name distinguishes several numbers of one widget, such as "Roll" */
    public static Adjustment named(String multiplierKey, String offsetKey, String name) {
        return new Adjustment(
                new NumberProperty(multiplierKey, (name + " multiplier").strip(), 1.0, -1000, 1000, 0.1,
                        Section.CORRECTION),
                new NumberProperty(offsetKey, (name + " offset").strip(), 0.0, -100_000, 100_000, 0.1,
                        Section.CORRECTION));
    }

    public double apply(StyleInput input, double value) {
        return value * input.get(multiplier) + input.get(offset);
    }

    public List<StyleProperty<?>> properties() {
        return List.of(multiplier, offset);
    }
}
