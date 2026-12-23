package com.nikipo.ardupilotoverlay.ui;

import com.nikipo.ardupilotoverlay.ui.control.Dialogs;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Rectangle2D;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.scene.input.KeyCombination;
import javafx.stage.Screen;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.Objects;

public class MainWindow {

    private final Stage stage;
    private final Scene scene;

    public MainWindow(Stage stage) throws IOException {

        this.stage = stage;

        Rectangle2D bounds = Screen.getPrimary().getVisualBounds();

        FXMLLoader loader = new FXMLLoader(
                Objects.requireNonNull(
                        getClass().getResource("/fxml/MainLayout.fxml")
                )
        );

        Parent root = loader.load();

        MainLayoutController controller = loader.getController();

        scene = new Scene(
                root,
                Math.max(1100, bounds.getWidth() * 0.8),
                Math.max(700, bounds.getHeight() * 0.8)
        );

        scene.getStylesheets().add(Dialogs.THEME);

        UIOrchestrator orchestrator = new UIOrchestrator(controller);
        controller.setOrchestrator(orchestrator);

        orchestrator.show(WizardStep.HOME);

        stage.setTitle("ArduPilot Telemetry Overlay");
        stage.getIcons().add(new Image(Objects.requireNonNull(getClass().getResourceAsStream("/icon.png"))));
        // Prevent controls from being compressed below the layout dimensions
        // used by the FXML view.
        stage.setMinWidth(1100);
        stage.setMinHeight(700);
        stage.setScene(scene);

        scene.getAccelerators().put(KeyCombination.keyCombination("Shortcut+S"), controller::saveProject);
        ProjectSaver.startAutosave();
        stage.setOnCloseRequest(event -> {
            if (!ProjectSaver.confirmLeavingProject(stage)) {
                event.consume();
            }
        });
    }

    public void show() {
        stage.show();
    }
}