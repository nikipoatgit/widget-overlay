package com.nikipo.ardupilotoverlay.ui.control;

import javafx.beans.binding.Bindings;
import javafx.beans.property.BooleanProperty;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.Tooltip;
import javafx.util.Duration;

/** A small on/off button with only an icon: dark when on, like a ticked check box. Its tip names it and its state. */
public final class SymbolToggle extends ToggleButton {

    public SymbolToggle(Symbol symbol, String name, String description, BooleanProperty setting) {
        getStyleClass().add("symbol-toggle");
        setGraphic(symbol.createIcon());
        setAccessibleText(name);
        selectedProperty().bindBidirectional(setting);
        Tooltip tip = new Tooltip();
        tip.textProperty().bind(Bindings.createStringBinding(
                () -> name + (isSelected() ? ": on\n" : ": off\n") + description, selectedProperty()));
        // The icons are only explained here, so the tip must not keep the user waiting.
        tip.setShowDelay(Duration.millis(200));
        setTooltip(tip);
    }
}
