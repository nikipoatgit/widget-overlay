package com.nikipo.widgetoverlay.ui;

import com.nikipo.widgetoverlay.ui.control.Dialogs;
import javafx.application.HostServices;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Spinner;
import javafx.scene.control.TextInputControl;
import javafx.scene.image.Image;
import javafx.scene.input.KeyCombination;
import javafx.stage.Screen;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.Objects;

public class MainWindow {

    private static final double MIN_WIDTH = 1100;
    private static final double MIN_HEIGHT = 700;
    private static final double TITLE_BAR_HEIGHT = 40;

    private final Stage stage;
    private final Scene scene;
    private final MainLayoutController controller;

    public MainWindow(Stage stage) throws IOException {

        this.stage = stage;

        Rectangle2D bounds = Screen.getPrimary().getVisualBounds();

        FXMLLoader loader = new FXMLLoader(
                Objects.requireNonNull(
                        getClass().getResource("/fxml/MainLayout.fxml")));

        Parent root = loader.load();

        controller = loader.getController();

        scene = new Scene(
                root,
                Math.min(bounds.getWidth(), Math.max(MIN_WIDTH, bounds.getWidth() * 0.8)),
                Math.min(bounds.getHeight() - TITLE_BAR_HEIGHT, Math.max(MIN_HEIGHT, bounds.getHeight() * 0.8)));

        scene.getStylesheets().add(Dialogs.THEME);

        UIOrchestrator orchestrator = new UIOrchestrator(controller);
        controller.setOrchestrator(orchestrator);

        orchestrator.show(WizardStep.HOME);

        stage.setTitle("Widget Overlay");
        stage.getIcons().add(new Image(Objects.requireNonNull(getClass().getResourceAsStream("/icon.png"))));
        // Prevent controls from being compressed below the layout dimensions
        // used by the FXML view, unless the screen itself is smaller.
        stage.setMinWidth(Math.min(MIN_WIDTH, bounds.getWidth()));
        stage.setMinHeight(Math.min(MIN_HEIGHT, bounds.getHeight()));
        stage.setMaximized(bounds.getWidth() < MIN_WIDTH || bounds.getHeight() < MIN_HEIGHT + TITLE_BAR_HEIGHT);
        stage.setScene(scene);

        scene.getAccelerators().put(KeyCombination.keyCombination("Shortcut+S"), this::save);
        ProjectSaver.startAutosave();
        stage.setOnCloseRequest(event -> {
            commitTypedValue();
            if (!ProjectSaver.confirmLeavingProject(stage)) {
                event.consume();
            }
        });
    }

    /** Fields store what was typed when they lose the focus. */
    private void commitTypedValue() {
        scene.getRoot().requestFocus();
    }

    /** Saves including the value that is being typed, and lets the user go on typing. */
    private void save() {
        Node focused = scene.getFocusOwner();
        TextInputControl input = focused instanceof Spinner<?> spinner ? spinner.getEditor()
                : focused instanceof TextInputControl text ? text : null;
        int anchor = input == null ? 0 : input.getAnchor();
        int caret = input == null ? 0 : input.getCaretPosition();
        commitTypedValue();
        controller.saveProject();
        if (focused != null && focused.getScene() == scene) {
            focused.requestFocus();
            if (input != null) {
                // Getting the focus selects the whole text.
                input.selectRange(anchor, caret);
            }
        }
    }

    public void show() {
        stage.show();
    }

    public void lookForUpdates(HostServices browser) {
        controller.lookForUpdates(browser);
    }
}