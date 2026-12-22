package com.nikipo.ardupilotoverlay.ui.controllers;

import com.nikipo.ardupilotoverlay.project.ProjectManager;
import com.nikipo.ardupilotoverlay.project.WizardStep;
import com.nikipo.ardupilotoverlay.ui.Navigable;
import com.nikipo.ardupilotoverlay.ui.ProjectSaver;
import com.nikipo.ardupilotoverlay.ui.UIOrchestrator;
import javafx.fxml.FXML;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

import java.nio.file.Path;

import static com.nikipo.ardupilotoverlay.util.FileFilters.PROJECT;
import static com.nikipo.ardupilotoverlay.util.FileUtility.chooseFile;

public class HomeController implements Navigable {
    @FXML private VBox root;
    private UIOrchestrator orchestrator;

    @Override
    public void setOrchestrator(UIOrchestrator orchestrator) {
        this.orchestrator = orchestrator;
    }

    @FXML
    private void onNewProject() {
        if (ProjectSaver.confirmLeavingProject(window())) {
            ProjectManager.getInstance().closeProject();
            orchestrator.show(WizardStep.VIDEO);
        }
    }

    @FXML
    private void onOpenProject() {
        if (!ProjectSaver.confirmLeavingProject(window())) {
            return;
        }
        Path file = chooseFile(window(), "Open Project", PROJECT);
        if (file != null) {
            orchestrator.runInBackground("Cannot open project",
                    () -> ProjectManager.getInstance().openProject(file),
                    () -> orchestrator.show(orchestrator.canNavigateTo(WizardStep.OVERLAY)
                            ? WizardStep.OVERLAY : WizardStep.PROJECT));
        }
    }

    private Window window() {
        return root.getScene().getWindow();
    }
}
