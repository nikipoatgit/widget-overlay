package com.nikipo.widgetoverlay.overlay.editor;

import com.nikipo.widgetoverlay.overlay.editor.command.ChangePropertyCommand;
import com.nikipo.widgetoverlay.overlay.editor.command.CommandStack;
import com.nikipo.widgetoverlay.overlay.model.UnitSystem;
import com.nikipo.widgetoverlay.overlay.model.WidgetInstance;
import com.nikipo.widgetoverlay.overlay.widget.Section;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;
import com.nikipo.widgetoverlay.overlay.widget.StyleProperty;
import com.nikipo.widgetoverlay.overlay.widget.StyleProperty.ChoiceProperty;
import com.nikipo.widgetoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.widgetoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.widgetoverlay.overlay.widget.StyleProperty.NumberProperty;
import com.nikipo.widgetoverlay.overlay.widget.StyleProperty.TextProperty;
import com.nikipo.widgetoverlay.ui.control.NumberSpinner;
import com.nikipo.widgetoverlay.ui.control.Symbol;
import com.nikipo.widgetoverlay.ui.control.SymbolButton;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ColorPicker;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.control.TextField;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;
import java.util.function.DoubleUnaryOperator;
import java.util.function.Function;

/** One setting: its name, a control that suits its kind, and a button to return to the default. */
final class PropertyRow extends GridPane {

    /** Settings of these sections are judged by eye, which is easier with a slider. */
    private static final Set<Section> WITH_SLIDER =
            EnumSet.of(Section.LAYOUT, Section.BACKGROUND, Section.BORDER, Section.SHADOW);

    private final WidgetInstance widget;
    private final StyleProperty<?> property;
    private final UnitSystem units;
    private final CommandStack commands;
    private final DoubleUnaryOperator sliderSnap;
    private final Runnable onChange;
    private final Button reset = new SymbolButton(Symbol.RESET, "Back to the default");

    /**
     * @param sliderSnap changes the number while the slider is dragged, so that it stops at certain values
     * @param onChange   called after the user changed the setting
     */
    PropertyRow(WidgetInstance widget, StyleProperty<?> property, UnitSystem units, CommandStack commands,
                DoubleUnaryOperator sliderSnap, Runnable onChange) {
        this.widget = widget;
        this.property = property;
        this.units = units;
        this.commands = commands;
        this.sliderSnap = sliderSnap;
        this.onChange = onChange;
        setHgap(6);
        setVgap(2);
        ColumnConstraints labels = new ColumnConstraints();
        labels.setPercentWidth(42);
        ColumnConstraints controls = new ColumnConstraints();
        controls.setHgrow(Priority.ALWAYS);
        getColumnConstraints().addAll(labels, controls, new ColumnConstraints(20));

        reset.getStyleClass().add("reset-button");
        reset.setOnAction(event -> {
            store(null);
            showControls();
        });
        showControls();
    }

    /** Whether the user set something else than the default. */
    boolean isChanged() {
        return stored() != null;
    }

    /** What the setting is now, including defaults that follow the unit system. */
    private <T> T value(StyleProperty<T> setting) {
        return new StyleInput(null, widget.getProperties(), units).get(setting);
    }

    private Object stored() {
        return widget.getProperties().get(property.key());
    }

    private void showControls() {
        getChildren().clear();
        reset.setVisible(isChanged());
        switch (property) {
            case NumberProperty number -> addNumber(property.label(), number, value(number),
                    WITH_SLIDER.contains(number.section()), value -> value);
            case ColorProperty color -> addColor(color);
            case FlagProperty flag -> {
                CheckBox box = new CheckBox();
                box.setSelected(value(flag));
                box.setOnAction(event -> change(box.isSelected()));
                addControl(property.label(), box);
            }
            case ChoiceProperty choice -> {
                ComboBox<String> box = new ComboBox<>();
                box.getItems().setAll(choice.options());
                box.setValue(value(choice));
                box.setOnAction(event -> change(box.getValue()));
                addControl(property.label(), box);
            }
            case TextProperty text -> {
                TextField field = new TextField(value(text));
                field.setOnAction(event -> change(field.getText()));
                field.focusedProperty().addListener((observable, wasFocused, focused) -> {
                    if (!focused) {
                        change(field.getText());
                    }
                });
                addControl(property.label(), field);
            }
        }
        add(reset, 2, 0);
    }

    private void addColor(ColorProperty property) {
        Color color = Color.web(value(property));
        ColorPicker picker = new ColorPicker(color);
        addControl(property.label(), picker);
        // The palette of the picker has only solid colours, so it must not change the opacity.
        picker.setOnAction(event -> change(toHex(picker.getValue(), Color.web(value(property)).getOpacity())));
        NumberProperty opacity = new NumberProperty(property.key(), property.label() + " opacity (%)", 100.0, 0, 100, 5,
                property.section());
        addNumber(opacity.label(), opacity, (double) Math.round(color.getOpacity() * 100), true,
                percent -> toHex(Color.web(value(property)), percent / 100));
    }

    /** @param toStored turns the shown number into the value of the setting */
    private void addNumber(String label, NumberProperty limits, double value, boolean withSlider,
                           Function<Double, Object> toStored) {
        NumberSpinner spinner = new NumberSpinner(limits.min(), limits.max(), value, limits.step());
        addControl(label, spinner);
        // A typed number beyond the limits is reported as well, although the field then shows the limit.
        if (!withSlider) {
            spinner.valueProperty().addListener(
                    (observable, old, number) -> change(toStored.apply(limits.read(number))));
            return;
        }
        Slider slider = new Slider(limits.min(), limits.max(), value);
        slider.setBlockIncrement(limits.step());
        add(slider, 0, getRowCount(), 2, 1);
        spinner.valueProperty().addListener((observable, old, number) -> {
            if (!slider.isValueChanging()) {
                slider.setValue(number);
                change(toStored.apply(limits.read(number)));
            }
        });
        // JavaFX counts only a press on the thumb as dragging, but the line beside it can be dragged as well.
        slider.addEventFilter(MouseEvent.MOUSE_PRESSED, event -> slider.setValueChanging(true));
        slider.addEventFilter(MouseEvent.MOUSE_RELEASED, event -> slider.setValueChanging(false));
        // While dragging, the video already shows the result. Only the end of the movement can be undone.
        Object[] before = new Object[1];
        slider.valueProperty().addListener((observable, old, number) -> {
            double rounded = Math.round(number.doubleValue() / limits.step()) * limits.step();
            if (slider.isValueChanging()) {
                rounded = sliderSnap.applyAsDouble(rounded);
                spinner.getValueFactory().setValue(rounded);
                widget.setProperty(property.key(), toStored.apply(rounded));
            } else if (Math.abs(rounded - spinner.getValue()) >= limits.step()) {
                spinner.getValueFactory().setValue(rounded);
            }
        });
        slider.valueChangingProperty().addListener((observable, wasChanging, changing) -> {
            if (changing) {
                before[0] = stored();
            } else {
                Object result = toStored.apply(spinner.getValue());
                widget.setProperty(property.key(), before[0]);
                change(result);
                slider.setValue(spinner.getValue());
            }
        });
    }

    private void addControl(String text, Region control) {
        Label label = new Label(text);
        label.setWrapText(true);
        control.setMinWidth(0);
        control.setMaxWidth(Double.MAX_VALUE);
        addRow(getRowCount(), label, control);
    }

    private void change(Object value) {
        if (!Objects.equals(value(property), value)) {
            store(value);
        }
    }

    private void store(Object value) {
        commands.execute(new ChangePropertyCommand<>(
                newValue -> widget.setProperty(property.key(), newValue), stored(), value));
        reset.setVisible(isChanged());
        onChange.run();
    }

    private static String toHex(Color color, double opacity) {
        return String.format("#%02x%02x%02x%02x", Math.round(color.getRed() * 255),
                Math.round(color.getGreen() * 255), Math.round(color.getBlue() * 255), Math.round(opacity * 255));
    }
}
