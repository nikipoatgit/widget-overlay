package com.nikipo.ardupilotoverlay.ui.page;

import com.nikipo.ardupilotoverlay.project.ProjectManager;
import com.nikipo.ardupilotoverlay.settings.RecentProjects;
import com.nikipo.ardupilotoverlay.ui.Navigable;
import com.nikipo.ardupilotoverlay.ui.ProjectSaver;
import com.nikipo.ardupilotoverlay.ui.UIOrchestrator;
import com.nikipo.ardupilotoverlay.ui.WizardStep;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.OverrunStyle;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

import java.nio.file.Files;
import java.nio.file.Path;

import static com.nikipo.ardupilotoverlay.ui.control.FileDialogs.PROJECT;
import static com.nikipo.ardupilotoverlay.ui.control.FileDialogs.chooseFile;
import static com.nikipo.ardupilotoverlay.util.FileUtility.getFileNameWithoutExtension;

public class HomeController implements Navigable {
    @FXML
    private VBox root;
    @FXML
    private VBox recentProjects;
    private UIOrchestrator orchestrator;

    @FXML
    private void initialize() {
        // Files on a drive that is not connected at the moment are left out, but not forgotten.
        for (Path file : RecentProjects.getInstance().files()) {
            if (Files.exists(file)) {
                recentProjects.getChildren().add(createRecentProject(file));
            }
        }
        boolean any = recentProjects.getChildren().size() > 1;
        recentProjects.setVisible(any);
        recentProjects.setManaged(any);
    }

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
            open(file);
        }
    }

    private Button createRecentProject(Path file) {
        Label folder = new Label(file.getParent().toString());
        folder.setTextOverrun(OverrunStyle.CENTER_ELLIPSIS);
        folder.getStyleClass().add("secondary-label");
        String name = getFileNameWithoutExtension(file);
        Button button = new Button(null, new VBox(new Label(name), folder));
        button.setAccessibleText(name);
        button.setMaxWidth(Double.MAX_VALUE);
        button.getStyleClass().add("recent-project");
        button.setOnAction(event -> {
            if (ProjectSaver.confirmLeavingProject(window())) {
                open(file);
            }
        });
        return button;
    }

    private void open(Path file) {
        orchestrator.runInBackground("Cannot open project",
                () -> ProjectManager.getInstance().openProject(file),
                () -> {
                    RecentProjects.getInstance().add(file);
                    orchestrator.show(orchestrator.canNavigateTo(WizardStep.OVERLAY)
                            ? WizardStep.OVERLAY : WizardStep.PROJECT);
                });
    }

    private Window window() {
        return root.getScene().getWindow();
    }
}
