package com.nikipo.widgetoverlay.ui.page;

import com.nikipo.widgetoverlay.overlay.editor.OverlayEditorView;
import com.nikipo.widgetoverlay.project.ProjectManager;
import com.nikipo.widgetoverlay.settings.RecentProjects;
import com.nikipo.widgetoverlay.ui.Navigable;
import com.nikipo.widgetoverlay.ui.ProjectSaver;
import com.nikipo.widgetoverlay.ui.UIOrchestrator;
import com.nikipo.widgetoverlay.ui.WizardStep;
import com.nikipo.widgetoverlay.ui.control.Dialogs;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.OverrunStyle;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static com.nikipo.widgetoverlay.ui.control.FileDialogs.PROJECT;
import static com.nikipo.widgetoverlay.ui.control.FileDialogs.chooseFile;
import static com.nikipo.widgetoverlay.util.FileUtility.getFileNameWithoutExtension;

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
        orchestrator.setWidgetStore(OverlayEditorView.widgetStore());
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
                () -> {
                    // Right after the start they may not be there yet.
                    OverlayEditorView.widgetStore().load();
                    ProjectManager.getInstance().openProject(file);
                },
                () -> {
                    RecentProjects.getInstance().add(file);
                    orchestrator.show(orchestrator.canNavigateTo(WizardStep.OVERLAY)
                            ? WizardStep.OVERLAY : WizardStep.PROJECT);
                    showMissingStyles();
                });
    }

    private static void showMissingStyles() {
        List<String> missing = OverlayEditorView.missingStyles(ProjectManager.getInstance().getCurrentProject());
        if (!missing.isEmpty()) {
            Dialogs.showError("Some widget styles are not installed", "This project uses styles that this app does not "
                    + "have: " + String.join(", ", missing) + ". Another style is shown instead. Look for new widgets "
                    + "with the bell at the top. If there is no bell, update the app. The project keeps its styles "
                    + "until you choose others.");
        }
    }

    private Window window() {
        return root.getScene().getWindow();
    }
}
