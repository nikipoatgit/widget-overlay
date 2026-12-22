package com.nikipo.ardupilotoverlay.overlay.widget;

import com.nikipo.ardupilotoverlay.overlay.model.UnitSystem;

import java.awt.Color;
import java.util.Map;

/**
 * Everything a style needs to draw one widget at one moment.
 *
 * @param value      the telemetry value, or null when there is none
 * @param properties the values the user changed, by property key
 */
public record StyleInput(Object value, Map<String, Object> properties, UnitSystem units) {

    public StyleInput {
        properties = Map.copyOf(properties);
    }

    public <T> T get(StyleProperty<T> property) {
        return property.read(stored(property));
    }

    private Object stored(StyleProperty<?> property) {
        Object stored = properties.get(property.key());
        return stored == null && property instanceof StyleProperty.NumberProperty number
                ? units.convertScale(number.defaultValue(), number.unit()) : stored;
    }

    public Color color(StyleProperty.ColorProperty property) {
        return new Color((int) Long.parseLong(toArgb(get(property)), 16), true);
    }

    private static String toArgb(String rgba) {
        return rgba.substring(7) + rgba.substring(1, 7);
    }
}
