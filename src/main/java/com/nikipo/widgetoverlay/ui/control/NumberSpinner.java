package com.nikipo.widgetoverlay.ui.control;

import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.util.StringConverter;

import java.math.BigDecimal;

/** Editable number field that ignores invalid text and accepts typed values when it loses focus. */
public final class NumberSpinner extends Spinner<Double> {

    public NumberSpinner(double min, double max, double value, double step) {
        var values = new SpinnerValueFactory.DoubleSpinnerValueFactory(min, max, value, step);
        values.setConverter(new StringConverter<>() {
            @Override
            public String toString(Double number) {
                // Rounding hides artefacts such as 0.30000000000000004.
                return number == null ? "" : BigDecimal.valueOf(Math.round(number * 1e6) / 1e6)
                        .stripTrailingZeros().toPlainString();
            }

            @Override
            public Double fromString(String text) {
                try {
                    double number = Double.parseDouble(text.trim());
                    // Listeners would otherwise see the typed number before it is limited.
                    return Double.isNaN(number) ? getValue() : Double.valueOf(Math.clamp(number, min, max));
                } catch (NumberFormatException e) {
                    return getValue();
                }
            }
        });
        setValueFactory(values);
        setEditable(true);
        getEditor().focusedProperty().addListener((observable, wasFocused, focused) -> {
            if (!focused) {
                commitValue();
                getEditor().setText(values.getConverter().toString(getValue()));
            }
        });
    }
}
