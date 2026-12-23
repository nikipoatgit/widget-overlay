package com.nikipo.ardupilotoverlay.ui.page;

import com.nikipo.ardupilotoverlay.export.Exporter;
import com.nikipo.ardupilotoverlay.ui.control.Dialogs;
import com.nikipo.ardupilotoverlay.ui.control.TimelineSlider;
import javafx.concurrent.Task;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.VBox;
import javafx.stage.Window;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;
import java.util.concurrent.CancellationException;

/** Exports the project and shows the progress. It blocks the window, so the project cannot change meanwhile. */
public final class ExportDialog extends Dialog<Void> {

    private static final Logger logger = LoggerFactory.getLogger(ExportDialog.class);

    private final Label title = new Label("Exporting");
    private final Label status = new Label("Preparing...");
    private final ProgressBar bar = new ProgressBar();
    private final Task<Void> task;

    public ExportDialog(Window owner, Exporter exporter, Path file) {
        initOwner(owner);
        setTitle("Export");
        title.getStyleClass().add("panel-header");
        status.setWrapText(true);
        status.getStyleClass().add("secondary-label");
        bar.setMaxWidth(Double.MAX_VALUE);
        VBox content = new VBox(12, title, bar, status);
        content.setPrefWidth(420);
        getDialogPane().setContent(content);
        getDialogPane().getButtonTypes().add(ButtonType.CANCEL);
        Dialogs.applyTheme(this);

        task = createTask(exporter, file);
        bar.progressProperty().bind(task.progressProperty());
        status.textProperty().bind(task.messageProperty());
        task.setOnSucceeded(event -> finish("Export finished", "Saved to " + file));
        task.setOnFailed(event -> {
            logger.error("Export failed", task.getException());
            finish("Export failed", task.getException().getMessage());
        });
        // Closing the dialog in any way cancels an export that is still running.
        setOnHidden(event -> task.cancel(false));
        Thread thread = new Thread(task, "export");
        setOnShown(event -> thread.start());
        // Unfinished files are removed even if the app is closed meanwhile.
        thread.setDaemon(false);
    }

    private static Task<Void> createTask(Exporter exporter, Path file) {
        return new Task<>() {
            @Override
            protected Void call() throws Exception {
                long start = System.nanoTime();
                try {
                    exporter.export(file, (done, all) -> {
                        updateProgress(done, all);
                        double seconds = (System.nanoTime() - start) / 1e9;
                        // The first pictures are slow, so they say little about the rest.
                        updateMessage(seconds < 3 ? "Starting..."
                                : done * 100L / all + " %   " + TimelineSlider.format(seconds / done * (all - done))
                                        + " left");
                    }, this::isCancelled);
                    logger.info("Exported {} in {} s", file, (System.nanoTime() - start) / 1_000_000_000);
                } catch (CancellationException e) {
                    logger.info("Export cancelled");
                }
                return null;
            }
        };
    }

    private void finish(String result, String details) {
        title.setText(result);
        status.textProperty().unbind();
        status.setText(details);
        bar.setVisible(false);
        bar.setManaged(false);
        getDialogPane().getButtonTypes().setAll(ButtonType.CLOSE);
        getDialogPane().getScene().getWindow().sizeToScene();
    }
}
