package com.nikipo.widgetoverlay.ui;

import com.nikipo.widgetoverlay.overlay.widget.WidgetStore;
import com.nikipo.widgetoverlay.project.ProjectManager;
import javafx.animation.PauseTransition;
import javafx.application.HostServices;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.util.Duration;

import java.util.EnumMap;
import java.util.Map;

/** Moves between the wizard steps and saves the project. */
public class NavigationBarController {
    private final Map<WizardStep, Button> steps = new EnumMap<>(WizardStep.class);
    private final PauseTransition savedMessage = new PauseTransition(Duration.seconds(2));
    private UIOrchestrator orchestrator;
    private WidgetStore widgetStore;

    @FXML
    private Button homeButton;
    @FXML
    private Button videoButton;
    @FXML
    private Button projectButton;
    @FXML
    private Button telemetryButton;
    @FXML
    private Button overlayButton;
    @FXML
    private Button exportButton;
    @FXML
    private Label savedLabel;
    @FXML
    private Button saveButton;
    @FXML
    private NotificationButton notificationButton;

    @FXML
    private void initialize() {
        steps.put(WizardStep.HOME, homeButton);
        steps.put(WizardStep.VIDEO, videoButton);
        steps.put(WizardStep.PROJECT, projectButton);
        steps.put(WizardStep.TELEMETRY, telemetryButton);
        steps.put(WizardStep.OVERLAY, overlayButton);
        steps.put(WizardStep.EXPORT, exportButton);
        steps.forEach((step, button) -> button.setOnAction(event -> orchestrator.show(step)));
        savedMessage.setOnFinished(event -> savedLabel.setVisible(false));
    }

    public void setOrchestrator(UIOrchestrator orchestrator) {
        this.orchestrator = orchestrator;
    }

    public void refresh(WizardStep currentStep) {
        steps.forEach((step, button) -> {
            button.setDisable(!orchestrator.canNavigateTo(step));
            button.getStyleClass().remove("breadcrumb-active");
            if (step == currentStep) {
                button.getStyleClass().add("breadcrumb-active");
            }
        });
        saveButton.setDisable(ProjectManager.getInstance().getCurrentProject() == null);
    }

    void setWidgetStore(WidgetStore store) {
        widgetStore = store;
    }

    void lookForUpdates(HostServices browser) {
        new UpdateNotifier(notificationButton, browser, widgetStore).start();
    }

    @FXML
    private void openSettings() {
        new SettingsDialog(saveButton.getScene().getWindow()).show();
    }

    @FXML
    void save() {
        if (ProjectSaver.save(saveButton.getScene().getWindow())) {
            savedLabel.setVisible(true);
            savedMessage.playFromStart();
        }
    }
}
