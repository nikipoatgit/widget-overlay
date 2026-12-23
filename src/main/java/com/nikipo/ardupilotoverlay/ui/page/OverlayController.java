package com.nikipo.ardupilotoverlay.ui.page;

import com.nikipo.ardupilotoverlay.overlay.editor.OverlayEditorView;
import com.nikipo.ardupilotoverlay.project.ProjectManager;
import com.nikipo.ardupilotoverlay.ui.Navigable;
import com.nikipo.ardupilotoverlay.ui.UIOrchestrator;
import com.nikipo.ardupilotoverlay.ui.WizardStep;
import javafx.fxml.FXML;
import javafx.scene.layout.BorderPane;

public final class OverlayController implements Navigable {
    @FXML
    private BorderPane root;
    private OverlayEditorView editor;

    @Override
    public void setOrchestrator(UIOrchestrator orchestrator) {
        ProjectManager manager = ProjectManager.getInstance();
        editor = new OverlayEditorView(manager.getCurrentProject(), manager.getVideoEngine(),
                () -> orchestrator.show(WizardStep.EXPORT));
        root.setCenter(editor);
    }

    @Override
    public void close() {
        editor.close();
    }
}
