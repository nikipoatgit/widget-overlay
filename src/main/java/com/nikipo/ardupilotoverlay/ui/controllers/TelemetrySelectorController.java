package com.nikipo.ardupilotoverlay.ui.controllers;

import com.nikipo.ardupilotoverlay.project.Project;
import com.nikipo.ardupilotoverlay.project.ProjectManager;
import com.nikipo.ardupilotoverlay.project.WizardStep;
import com.nikipo.ardupilotoverlay.ui.Navigable;
import com.nikipo.ardupilotoverlay.ui.UIOrchestrator;
import javafx.fxml.FXML;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;

import java.nio.file.Path;

import static com.nikipo.ardupilotoverlay.util.FileFilters.TELEMETRY;
import static com.nikipo.ardupilotoverlay.util.FileUtility.chooseFile;

public class TelemetrySelectorController implements Navigable {
    private UIOrchestrator orchestrator;

    @FXML private Label currentFileLabel;
    @FXML private Hyperlink keepLink;

    @FXML
    private void initialize() {
        Project project = ProjectManager.getInstance().getCurrentProject();
        if (project.getTelemetry() != null) {
            currentFileLabel.setText("Current file: " + project.getTelemetryFile().getFileName());
            keepLink.setVisible(true);
        }
    }

    @Override
    public void setOrchestrator(UIOrchestrator orchestrator) {
        this.orchestrator = orchestrator;
    }

    @FXML
    private void onSelectTelemetry() {
        Path file = chooseFile(keepLink.getScene().getWindow(), "Select Telemetry File", TELEMETRY);
        if (file != null) {
            orchestrator.runInBackground("Cannot load telemetry",
                    () -> ProjectManager.getInstance().loadTelemetry(file),
                    () -> orchestrator.show(WizardStep.OVERLAY));
        }
    }

    @FXML
    private void onKeep() {
        orchestrator.show(WizardStep.OVERLAY);
    }
}
