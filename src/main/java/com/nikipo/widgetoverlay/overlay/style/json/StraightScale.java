package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.style.Drawing;
import com.nikipo.widgetoverlay.overlay.style.Limits;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;

import java.util.function.ToDoubleFunction;

/** Where values lie on a scale, as fractions from 0 to 1. Without other fields it goes from limit to limit. */
interface StraightScale {

    double fraction(StyleInput input, double value);

    /**
     * With "around", a number, the scale goes from minus this number to plus this number and has zero in its
     * middle, which suits climb rates. "curve" gives small values more room there, in percent below 100.
     */
    static StraightScale read(Fields fields) {
        if (fields.has("around")) {
            return new Around(fields.numberFrom(0.001, "around"), curve(fields));
        }
        Limits limits = fields.limits();
        return limits::fraction;
    }

    private static ToDoubleFunction<StyleInput> curve(Fields fields) {
        if (!fields.has("curve")) {
            return input -> 0;
        }
        fields.numberFrom(0, "curve");
        return fields.numberTo(99, "curve");
    }

    /** @param end the number at both ends */
    record Around(ToDoubleFunction<StyleInput> end, ToDoubleFunction<StyleInput> curve) implements StraightScale {

        @Override
        public double fraction(StyleInput input, double value) {
            double part = Drawing.fraction(Math.abs(value), 0, end.applyAsDouble(input));
            return 0.5 + Math.signum(value) * reach(input, part) / 2;
        }

        /** How far a part of the end value is from the middle, compared to the end. */
        double reach(StyleInput input, double part) {
            return Math.pow(part, 1 - curve.applyAsDouble(input) / 100);
        }
    }
}
