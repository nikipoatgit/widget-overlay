package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.style.Limits;
import com.nikipo.widgetoverlay.overlay.style.NumberReading;
import com.nikipo.widgetoverlay.overlay.style.Subject;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;

import java.util.function.ToDoubleFunction;

/**
 * The part of a scale that is filled: from its start, or with "fromZero" from zero, to the value. Both ends are
 * fractions of the scale, and the second may be the lower one. With "missingAsZero", a missing value counts as 0.
 * For a map, the scale is the whole route and the value is the distance flown.
 *
 * <p>With "towards" (MAXIMUM or MINIMUM) the scale begins at zero and ends there, for widgets that show climbing and
 * sinking apart. With "by" (such as ROLL or AILERON, see {@link Angle}) it shows an angle from the middle, over "range" degrees in all.
 *
 * <p>Otherwise it is a {@link StraightScale}, which may go around zero.
 *
 * @param origin fraction where the filled part starts
 * @param value  fraction where it ends; NaN while there is no value
 */
record ValueRange(ToDoubleFunction<StyleInput> origin, ToDoubleFunction<StyleInput> value) {

    private enum End {
        MINIMUM, MAXIMUM
    }

    static ValueRange read(Fields fields) {
        if (fields.kind() == Subject.Kind.MAP) {
            return new ValueRange(input -> 0, RouteProgress::fraction);
        }
        if (fields.has("by")) {
            ToDoubleFunction<StyleInput> angle = Angle.read(fields, "by");
            ToDoubleFunction<StyleInput> range = fields.numberFrom(1, "range");
            return fields.has("towards") ? ofOneSide(angle, range, fields.word("towards", End.class))
                    : ofAngle(angle, range);
        }
        NumberReading reading = fields.numberReading();
        if (fields.has("towards")) {
            Limits limits = fields.limits();
            boolean up = fields.word("towards", End.class) == End.MAXIMUM;
            return new ValueRange(input -> 0, input -> {
                double value = reading.value(input);
                return Double.isFinite(value) ? limits.reach(input, value, up) : Double.NaN;
            });
        }
        StraightScale scale = StraightScale.read(fields);
        boolean fromZero = fields.has("fromZero") && fields.flag("fromZero");
        double missing = fields.has("missingAsZero") && fields.flag("missingAsZero") ? 0 : Double.NaN;
        return new ValueRange(fromZero ? input -> scale.fraction(input, 0) : input -> 0, input -> {
            double value = reading.value(input);
            double shown = Double.isFinite(value) ? value : missing;
            return Double.isFinite(shown) ? scale.fraction(input, shown) : Double.NaN;
        });
    }

    /** From the middle of the scale. The range is that of both sides together. */
    private static ValueRange ofAngle(ToDoubleFunction<StyleInput> angle, ToDoubleFunction<StyleInput> range) {
        return new ValueRange(input -> 0.5, input -> {
            double degrees = angle.applyAsDouble(input);
            return Double.isFinite(degrees)
                    ? Math.max(0, Math.min(1, 0.5 + degrees / range.applyAsDouble(input))) : Double.NaN;
        });
    }

    /** From the middle to one end, over half of the range. */
    private static ValueRange ofOneSide(ToDoubleFunction<StyleInput> angle, ToDoubleFunction<StyleInput> range,
                                        End end) {
        int side = end == End.MAXIMUM ? 1 : -1;
        return new ValueRange(input -> 0, input -> {
            double degrees = side * angle.applyAsDouble(input);
            return Double.isFinite(degrees)
                    ? Math.max(0, Math.min(1, 2 * degrees / range.applyAsDouble(input))) : Double.NaN;
        });
    }

    /** How much of one of several equal parts of the scale is filled, from 0 to 1. */
    double part(StyleInput input, int index, int count) {
        return Math.max(0, Math.min(index + 1, high(input) * count) - Math.max(index, low(input) * count));
    }

    boolean known(StyleInput input) {
        return Double.isFinite(value.applyAsDouble(input));
    }

    double start(StyleInput input) {
        return origin.applyAsDouble(input);
    }

    /** Without a value nothing is filled. */
    double end(StyleInput input) {
        double end = value.applyAsDouble(input);
        return Double.isFinite(end) ? end : start(input);
    }

    double low(StyleInput input) {
        return Math.min(start(input), end(input));
    }

    double high(StyleInput input) {
        return Math.max(start(input), end(input));
    }
}
