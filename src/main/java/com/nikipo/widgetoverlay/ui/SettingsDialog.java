package com.nikipo.widgetoverlay.ui;

import com.nikipo.widgetoverlay.settings.Settings;
import com.nikipo.widgetoverlay.ui.control.Dialogs;
import javafx.beans.property.BooleanProperty;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

/** The preferences for the whole app. Changes apply at once. */
public final class SettingsDialog extends Dialog<Void> {

    public SettingsDialog(Window owner) {
        initOwner(owner);
        setTitle("Settings");
        Label title = new Label("Settings");
        title.getStyleClass().add("panel-header");
        VBox content = new VBox(20, title,
                createSwitch("Autosave", "Saves your changes automatically once the project has a file.",
                        Settings.getInstance().autosaveProperty()),
                createSwitch("Look for updates", "Asks GitHub for a newer version each time the app starts.",
                        Settings.getInstance().lookForUpdatesProperty()));
        content.setPrefWidth(400);
        getDialogPane().setContent(content);
        getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        Dialogs.applyTheme(this);
    }

    private static Node createSwitch(String name, String description, BooleanProperty setting) {
        Label details = new Label(description);
        details.setWrapText(true);
        details.getStyleClass().add("secondary-label");
        VBox text = new VBox(2, new Label(name), details);
        HBox.setHgrow(text, Priority.ALWAYS);
        CheckBox control = new CheckBox();
        control.setAccessibleText(name);
        control.getStyleClass().add("switch");
        control.selectedProperty().bindBidirectional(setting);
        HBox row = new HBox(16, text, control);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }
}
