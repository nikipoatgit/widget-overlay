package com.nikipo.ardupilotoverlay.ui.control;

import javafx.scene.control.Alert;
import javafx.scene.control.Dialog;

import java.util.Objects;

public final class Dialogs {

    public static final String THEME =
            Objects.requireNonNull(Dialogs.class.getResource("/css/theme.css")).toExternalForm();

    private Dialogs() {
    }

    public static void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message);
        alert.setTitle(title);
        alert.setHeaderText(title);
        applyTheme(alert);
        alert.show();
    }

    /** Dialogs are windows of their own, so they do not get the look of the app by themselves. */
    public static void applyTheme(Dialog<?> dialog) {
        dialog.setGraphic(null);
        dialog.getDialogPane().getStylesheets().add(THEME);
    }
}
