package com.nikipo.widgetoverlay.ui.page;

import com.nikipo.widgetoverlay.project.Project;
import com.nikipo.widgetoverlay.project.ProjectManager;
import com.nikipo.widgetoverlay.ui.Navigable;
import com.nikipo.widgetoverlay.ui.UIOrchestrator;
import com.nikipo.widgetoverlay.ui.WizardStep;
import javafx.fxml.FXML;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;

import java.nio.file.Path;

import static com.nikipo.widgetoverlay.ui.control.FileDialogs.VIDEO;
import static com.nikipo.widgetoverlay.ui.control.FileDialogs.chooseFile;

public class MediaSelectorController implements Navigable {
    private final ProjectManager manager = ProjectManager.getInstance();
    private UIOrchestrator orchestrator;

    @FXML
    private Label currentFileLabel;
    @FXML
    private Hyperlink skipLink;

    @FXML
    private void initialize() {
        Project project = manager.getCurrentProject();
        if (project != null && project.getVideoFile() != null) {
            currentFileLabel.setText("Current video: " + project.getVideoFile().getFileName());
            skipLink.setText("Keep current video");
        }
    }

    @Override
    public void setOrchestrator(UIOrchestrator orchestrator) {
        this.orchestrator = orchestrator;
    }

    @FXML
    private void onSelectVideo() {
        Path video = chooseFile(skipLink.getScene().getWindow(), "Select Video", VIDEO);
        if (video != null) {
            orchestrator.runInBackground("Cannot open video",
                    () -> manager.loadVideo(video),
                    () -> orchestrator.show(WizardStep.PROJECT));
        }
    }

    @FXML
    private void onSkip() {
        if (manager.getCurrentProject() == null) {
            manager.newProjectWithoutVideo();
        }
        orchestrator.show(WizardStep.PROJECT);
    }
}
