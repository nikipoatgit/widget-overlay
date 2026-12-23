package com.nikipo.ardupilotoverlay.overlay.widget;

import java.util.List;

/**
 * A setting that a style offers to the user. The properties panel shows a
 * matching control for each kind. Widgets only store values that were changed.
 */
public sealed interface StyleProperty<T> {
    /** Name in the project file. Styles that share a key share the user's value. */
    String key();
    String label();
    T defaultValue();
    /** The part of the widget that the setting belongs to. */
    Section section();

    /** The stored value, or the default if nothing usable is stored. */
    T read(Object stored);

    /**
     * @param unit of the default value if the setting belongs to a scale, so that the default can follow
     *             the unit system; otherwise empty
     */
    record NumberProperty(String key, String label, Double defaultValue, double min, double max, double step,
                          Section section, String unit)
            implements StyleProperty<Double> {

        public NumberProperty(String key, String label, Double defaultValue, double min, double max, double step,
                              Section section) {
            this(key, label, defaultValue, min, max, step, section, "");
        }

        @Override
        public Double read(Object stored) {
            return stored instanceof Number number
                    ? Math.max(min, Math.min(max, number.doubleValue())) : defaultValue;
        }
    }

    /** Colours are stored as #rrggbbaa. */
    record ColorProperty(String key, String label, String defaultValue,
                         Section section)
            implements StyleProperty<String> {
        @Override
        public String read(Object stored) {
            return stored instanceof String color && color.matches("#[0-9a-fA-F]{8}") ? color : defaultValue;
        }
    }

    record FlagProperty(String key, String label, Boolean defaultValue,
                        Section section)
            implements StyleProperty<Boolean> {
        @Override
        public Boolean read(Object stored) {
            return stored instanceof Boolean flag ? flag : defaultValue;
        }
    }

    record ChoiceProperty(String key, String label, String defaultValue, List<String> options,
                          Section section)
            implements StyleProperty<String> {
        @Override
        public String read(Object stored) {
            return stored instanceof String choice && options.contains(choice) ? choice : defaultValue;
        }
    }

    record TextProperty(String key, String label, String defaultValue,
                        Section section)
            implements StyleProperty<String> {
        @Override
        public String read(Object stored) {
            return stored instanceof String text ? text : defaultValue;
        }
    }
}
