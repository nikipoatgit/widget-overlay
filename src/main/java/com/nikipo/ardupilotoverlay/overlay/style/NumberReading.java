package com.nikipo.ardupilotoverlay.overlay.style;

import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.TextProperty;

import java.util.List;
import java.util.Locale;

/** A single number with unit and decimals. */
public record NumberReading(TextProperty label, TextProperty unit, NumberProperty decimals,
                            Adjustment adjustment)
        implements Reading {

    public NumberReading(String label, String unit, int decimals) {
        this(new TextProperty("label", "Label", label, Section.CONTENT),
                new TextProperty("unit", "Unit", unit, Section.CONTENT),
                decimals(decimals),
                Adjustment.named("scale", "offset", "Value"));
    }

    public static NumberProperty decimals(int defaultValue) {
        return new NumberProperty("decimals", "Decimals", (double) defaultValue, 0, 8, 1, Section.CONTENT);
    }

    /** The number as displayed, after the user's correction and unit system, or NaN when there is none. */
    public double value(StyleInput input) {
        return input.value() instanceof Number number
                ? input.units().convert(adjustment.apply(input, number.doubleValue()), input.get(unit))
                : Double.NaN;
    }

    /** The unit before the user changed it. */
    public String usualUnit() {
        return unit.defaultValue();
    }

    @Override
    public String text(StyleInput input) {
        return format(value(input), input.get(decimals).intValue());
    }

    @Override
    public String unit(StyleInput input) {
        return Double.isFinite(value(input)) ? input.units().unitFor(input.get(unit)).strip() : "";
    }

    @Override
    public List<StyleProperty<?>> properties() {
        return List.of(label, unit, decimals, adjustment.multiplier(), adjustment.offset());
    }

    public static String format(double value, int digits) {
        if (!Double.isFinite(value)) {
            return MISSING;
        }
        String text = String.format(Locale.ROOT, "%." + digits + "f", value);
        // Values just below zero would otherwise flicker between 0 and -0.
        return text.matches("-0(\\.0*)?") ? text.substring(1) : text;
    }
}
