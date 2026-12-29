package com.nikipo.widgetoverlay.ui;

import com.nikipo.widgetoverlay.overlay.widget.WidgetStore;
import com.nikipo.widgetoverlay.project.Project;
import com.nikipo.widgetoverlay.project.ProjectManager;
import com.nikipo.widgetoverlay.ui.control.Dialogs;
import javafx.concurrent.Task;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.Objects;

/** Moves between wizard pages. Must be used on the JavaFX thread. */
public class UIOrchestrator {

    private static final Logger logger = LoggerFactory.getLogger(UIOrchestrator.class);

    /** Slow work that may fail with a message for the user. */
    public interface Work {
        void run() throws Exception;
    }

    private final MainLayoutController layout;
    private Navigable currentPage;

    public UIOrchestrator(MainLayoutController layout) {
        this.layout = layout;
    }

    /** Called by a page, because this package does not know the widgets. */
    public void setWidgetStore(WidgetStore store) {
        layout.setWidgetStore(store);
    }

    /**
     * Opens a page. Pages are created fresh each time and keep their state in
     * the project, so they are never out of date.
     */
    public void show(WizardStep step) {
        if (!canNavigateTo(step)) {
            return;
        }
        // Closed first, because both pages may play the same video.
        if (currentPage != null) {
            currentPage.close();
            currentPage = null;
        }
        try {
            FXMLLoader loader = new FXMLLoader(Objects.requireNonNull(
                    getClass().getResource(fxmlFor(step))));
            Parent root = loader.load();
            currentPage = loader.getController();
            currentPage.setOrchestrator(this);
            layout.showPage(root, step);
        } catch (IOException e) {
            logger.error("Failed to load page {}", step, e);
            Dialogs.showError("Cannot open page", "The " + step + " page failed to load.");
        }
    }

    public boolean canNavigateTo(WizardStep step) {
        Project project = ProjectManager.getInstance().getCurrentProject();
        return switch (step) {
            case HOME, VIDEO -> true;
            case PROJECT, TELEMETRY -> project != null;
            case OVERLAY, EXPORT -> project != null && project.getTelemetry() != null;
        };
    }

    /** Runs slow work while the window shows that it is loading. */
    public void runInBackground(String errorTitle, Work work, Runnable onSuccess) {
        Task<Void> task = new Task<>() {
            @Override
            protected Void call() throws Exception {
                work.run();
                return null;
            }
        };
        task.setOnSucceeded(event -> {
            layout.setLoading(false);
            onSuccess.run();
        });
        task.setOnFailed(event -> {
            layout.setLoading(false);
            logger.error(errorTitle, task.getException());
            Dialogs.showError(errorTitle, task.getException().getMessage());
        });
        layout.setLoading(true);
        Thread thread = new Thread(task, "loader");
        thread.setDaemon(true);
        thread.start();
    }

    private static String fxmlFor(WizardStep step) {
        return switch (step) {
            case HOME -> "/fxml/Home.fxml";
            case VIDEO -> "/fxml/MediaSelector.fxml";
            case PROJECT -> "/fxml/ProjectConfig.fxml";
            case TELEMETRY -> "/fxml/TelemetrySelector.fxml";
            case OVERLAY -> "/fxml/Overlay.fxml";
            case EXPORT -> "/fxml/Export.fxml";
        };
    }
}
