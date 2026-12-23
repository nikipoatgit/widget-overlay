package com.nikipo.ardupilotoverlay.overlay.style;

import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.util.List;

/** The two ends of a scale, which the user can change. They are in the displayed unit. */
public final class Limits {

    private final NumberProperty min;
    private final NumberProperty max;

    public Limits(Subject subject) {
        min = new NumberProperty("min", "Minimum", subject.min(), -100_000, 100_000, 1, Section.SCALE,
                subject.number().usualUnit());
        max = new NumberProperty("max", "Maximum", subject.max(), -100_000, 100_000, 1, Section.SCALE,
                subject.number().usualUnit());
    }

    public List<StyleProperty<?>> properties() {
        return List.of(min, max);
    }

    /** Where a value lies between the ends, from 0 to 1. A missing value counts as 0. */
    public double fraction(StyleInput input, double value) {
        return Drawing.fraction(value, input.get(min), input.get(max));
    }

    /** How far a value reaches from zero towards one end, from 0 to 1. */
    public double reach(StyleInput input, double value, boolean up) {
        double end = input.get(up ? max : min);
        return end > 0 == up ? Drawing.fraction(value, 0, end) : 0;
    }

    /** The number at a fraction of the scale, as text. */
    public String numberAt(StyleInput input, double fraction) {
        return number(valueAt(input, fraction));
    }

    /** A number of a scale, with decimals only if it needs them. */
    public static String number(double value) {
        double tenths = value * 10;
        return NumberReading.format(value, near(value) ? 0 : near(tenths) ? 1 : 2);
    }

    private static boolean near(double value) {
        return Math.abs(value - Math.rint(value)) < 1e-6;
    }

    /** The value at a fraction of the scale. */
    public double valueAt(StyleInput input, double fraction) {
        return input.get(min) + (input.get(max) - input.get(min)) * fraction;
    }
}
