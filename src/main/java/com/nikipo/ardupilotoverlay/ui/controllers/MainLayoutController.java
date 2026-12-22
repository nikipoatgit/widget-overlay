package com.nikipo.ardupilotoverlay.ui.controllers;

import com.nikipo.ardupilotoverlay.project.WizardStep;
import com.nikipo.ardupilotoverlay.ui.UIOrchestrator;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.layout.StackPane;

public class MainLayoutController {
    @FXML private Parent navigationBar;
    @FXML private NavigationBarController navigationBarController;
    @FXML private StackPane pageArea;
    @FXML private Node loadingPane;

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
