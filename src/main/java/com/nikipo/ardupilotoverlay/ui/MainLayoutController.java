package com.nikipo.ardupilotoverlay.ui;

import com.nikipo.ardupilotoverlay.util.AppVersion;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;

public class MainLayoutController {
    @FXML
    private Parent navigationBar;
    @FXML
    private NavigationBarController navigationBarController;
    @FXML
    private StackPane pageArea;
    @FXML
    private Node loadingPane;
    @FXML
    private Label versionLabel;

    @FXML
    private void initialize() {
        versionLabel.setText("Version " + AppVersion.CURRENT);
    }

    public void setOrchestrator(UIOrchestrator orchestrator) {
        navigationBarController.setOrchestrator(orchestrator);
    }

    public void showPage(Parent page, WizardStep step) {
        pageArea.getChildren().setAll(page);
        navigationBarController.refresh(step);
    }

    public void setLoading(boolean loading) {
        navigationBar.setDisable(loading);
        pageArea.setDisable(loading);
        loadingPane.setVisible(loading);
    }

    public void saveProject() {
        navigationBarController.save();
    }
}
