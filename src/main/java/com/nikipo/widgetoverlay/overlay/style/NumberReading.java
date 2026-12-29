package com.nikipo.widgetoverlay.overlay.style;

import com.nikipo.widgetoverlay.overlay.widget.Section;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;
import com.nikipo.widgetoverlay.overlay.widget.StyleProperty;
import com.nikipo.widgetoverlay.overlay.widget.StyleProperty.NumberProperty;
import com.nikipo.widgetoverlay.overlay.widget.StyleProperty.TextProperty;
import com.nikipo.widgetoverlay.overlay.widget.Target;

import java.util.List;
import java.util.Locale;

/**
 * A single number with unit and decimals. Of a target it is the distance.
 *
 * @param direction whether the number is a compass direction, which stays from 0 to 360 when it is corrected
 */
public record NumberReading(TextProperty label, TextProperty unit, NumberProperty decimals,
                            Adjustment adjustment, boolean direction)
        implements Reading {

    public NumberReading(String label, String unit, int decimals) {
        this(label, unit, decimals, false);
    }

    public NumberReading(String label, String unit, int decimals, boolean direction) {
        this(new TextProperty("label", "Label", label, Section.CONTENT),
                new TextProperty("unit", "Unit", unit, Section.CONTENT),
                decimals(decimals),
                Adjustment.named("scale", "offset", "Value"), direction);
    }

    public static NumberProperty decimals(int defaultValue) {
        return new NumberProperty("decimals", "Decimals", (double) defaultValue, 0, 8, 1, Section.CONTENT);
    }

    /** The number as displayed, after the user's correction and unit system, or NaN when there is none. */
    public double value(StyleInput input) {
        Object shown = input.value() instanceof Target target ? target.distance() : input.value();
        if (!(shown instanceof Number number)) {
            return Double.NaN;
        }
        // The offset is added last, so it is in the unit that the user sees.
        double value = input.units().convert(number.doubleValue() * input.get(adjustment.multiplier()),
                input.get(unit)) + input.get(adjustment.offset());
        return direction ? (value % 360 + 360) % 360 : value;
    }

    /** The unit before the user changed it. */
    public String usualUnit() {
        return unit.defaultValue();
    }

    @Override
    public String text(StyleInput input) {
        int digits = input.get(decimals).intValue();
        String text = format(value(input), digits);
        // Just before north a direction is rounded up to a full circle.
        return direction && text.equals(format(360, digits)) ? format(0, digits) : text;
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
