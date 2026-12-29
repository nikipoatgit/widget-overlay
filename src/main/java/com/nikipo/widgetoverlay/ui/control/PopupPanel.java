package com.nikipo.widgetoverlay.ui.control;

import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.layout.Region;
import javafx.stage.Popup;

/** A panel that opens below a button and closes with a click beside it. */
public final class PopupPanel extends Popup {

    public PopupPanel() {
        setAutoHide(true);
    }

    public void showBelow(Node button, Region content) {
        content.getStylesheets().setAll(button.getScene().getStylesheets());
        content.getStyleClass().setAll("root", "popup-panel");
        getContent().setAll(content);

        Bounds bounds = button.localToScreen(button.getBoundsInLocal());
        show(button, bounds.getMinX(), bounds.getMaxY() + 4);
        // Lines up with the right edge of the button, which is near the edge of the window.
        setX(bounds.getMaxX() - getWidth());
    }
}
