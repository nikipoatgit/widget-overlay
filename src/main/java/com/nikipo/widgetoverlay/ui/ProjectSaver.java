package com.nikipo.widgetoverlay.ui;

import com.nikipo.widgetoverlay.project.Project;
import com.nikipo.widgetoverlay.project.ProjectManager;
import com.nikipo.widgetoverlay.project.ProjectStore;
import com.nikipo.widgetoverlay.settings.RecentProjects;
import com.nikipo.widgetoverlay.settings.Settings;
import com.nikipo.widgetoverlay.ui.control.Dialogs;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.stage.Window;
import javafx.util.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Path;

import static com.nikipo.widgetoverlay.ui.control.FileDialogs.PROJECT;
import static com.nikipo.widgetoverlay.ui.control.FileDialogs.chooseSaveFile;

/** Saves the current project, asking the user where needed. */
public final class ProjectSaver {

    private static final Logger logger = LoggerFactory.getLogger(ProjectSaver.class);

    private static boolean autosaveFailed;

    private ProjectSaver() {
    }

    /** Saves changes regularly while autosave is on, once the project has a file. */
    public static void startAutosave() {
        Timeline timer = new Timeline(new KeyFrame(Duration.seconds(2), event -> autosave()));
        timer.setCycleCount(Animation.INDEFINITE);
        timer.play();
    }

    private static void autosave() {
        Project project = ProjectManager.getInstance().getCurrentProject();
        if (project == null || !Settings.getInstance().isAutosave()) {
            return;
        }
        try {
            ProjectStore.saveChanges(project);
            autosaveFailed = false;
        } catch (IOException e) {
            // Tried again at the next tick, but reported only once.
            if (!autosaveFailed) {
                autosaveFailed = true;
                logger.error("Autosave failed for {}", project.getFile(), e);
                Dialogs.showError("Autosave failed", "Cannot write to " + project.getFile());
            }
        }
    }

    /** Asks for a location the first time. Returns whether the project was saved. */
    public static boolean save(Window owner) {
        Project project = ProjectManager.getInstance().getCurrentProject();
        if (project == null) {
            return false;
        }
        Path file = project.getFile() != null ? project.getFile()
                : chooseSaveFile(owner, "Save Project", PROJECT, project.getName() + ".json");
        if (file == null) {
            return false;
        }
        try {
            ProjectStore.save(project, file);
            RecentProjects.getInstance().add(file);
            return true;
        } catch (IOException e) {
            logger.error("Failed to save project {}", file, e);
            Dialogs.showError("Cannot save project", "Cannot write to " + file
                    + ". Check that the folder exists, can be changed and has free space.");
            return false;
        }
    }

    /** Autosaves, or offers to save unsaved work. Returns false if the user wants to stay. */
    public static boolean confirmLeavingProject(Window owner) {
        autosave();
        Project project = ProjectManager.getInstance().getCurrentProject();
        if (project == null || !ProjectStore.hasUnsavedChanges(project)) {
            return true;
        }
        ButtonType save = new ButtonType("Save", ButtonBar.ButtonData.YES);
        ButtonType discard = new ButtonType("Don't Save", ButtonBar.ButtonData.NO);
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION,
                "Your changes will be lost if you don't save them.", save, discard, ButtonType.CANCEL);
        Dialogs.applyTheme(alert);
        alert.initOwner(owner);
        alert.setTitle("Unsaved changes");
        String name = project.getFile() != null
                ? project.getFile().getFileName().toString() : project.getName();
        alert.setHeaderText("Save changes to \"" + name + "\"?");
        ButtonType choice = alert.showAndWait().orElse(ButtonType.CANCEL);
        return choice == discard || (choice == save && save(owner));
    }
}
