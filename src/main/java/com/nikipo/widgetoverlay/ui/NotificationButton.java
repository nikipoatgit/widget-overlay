package com.nikipo.widgetoverlay.ui;

import com.nikipo.widgetoverlay.ui.control.PopupPanel;
import com.nikipo.widgetoverlay.ui.control.Symbol;
import com.nikipo.widgetoverlay.ui.control.SymbolButton;
import javafx.geometry.Insets;
import javafx.scene.Group;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;

import java.util.function.Consumer;

/** A bell with a dot that opens the list of notices. It takes no space until there is one. */
public final class NotificationButton extends SymbolButton {

    private final PopupPanel popup = new PopupPanel();
    private final VBox notices = new VBox(20);

    public NotificationButton() {
        Circle dot = new Circle(12, 2.5, 3.5);
        dot.getStyleClass().add("notification-dot");
        setGraphic(new Group(Symbol.BELL.createIcon(), dot));
        setTip("Notifications");
        setVisible(false);
        managedProperty().bind(visibleProperty());
        notices.setPrefWidth(280);
        setOnAction(event -> popup.showBelow(this, notices));
    }

    void closePanel() {
        popup.hide();
    }

    /** A notice whose text can change after its button was pressed. */
    record Notice(Label text, Button button) {

        void show(String details, boolean buttonShown) {
            text.setText(details);
            button.setVisible(buttonShown);
            button.setManaged(buttonShown);
        }
    }

    /** @param action what the button of the notice does */
    void add(String title, String details, String buttonText, Consumer<Notice> action) {
        Label header = new Label(title);
        header.getStyleClass().add("panel-header");
        Label text = new Label(details);
        text.setWrapText(true);
        text.getStyleClass().add("secondary-label");
        Button button = new Button(buttonText);
        button.setOnAction(event -> action.accept(new Notice(text, button)));
        VBox notice = new VBox(4, header, text, button);
        VBox.setMargin(button, new Insets(8, 0, 0, 0));
        notices.getChildren().add(notice);
        setVisible(true);
    }
}
