package com.nikipo.ardupilotoverlay.ui.control;

import javafx.scene.control.Button;
import javafx.scene.control.Tooltip;

/** A button with only an icon. Its tip says what it does. */
public class SymbolButton extends Button {

    private Symbol symbol;

    /** For FXML. */
    public SymbolButton() {
        getStyleClass().add("symbol-button");
        setTooltip(new Tooltip());
        accessibleTextProperty().bind(getTooltip().textProperty());
    }

    public SymbolButton(Symbol symbol, String tip) {
        this();
        setSymbol(symbol);
        setTip(tip);
    }

    public final Symbol getSymbol() { return symbol; }

    public final void setSymbol(Symbol symbol) {
        this.symbol = symbol;
        setGraphic(symbol.createIcon());
    }

    public final String getTip() { return getTooltip().getText(); }
    public final void setTip(String tip) { getTooltip().setText(tip); }
}
