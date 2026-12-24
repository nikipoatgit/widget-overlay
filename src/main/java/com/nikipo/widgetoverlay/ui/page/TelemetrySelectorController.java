package com.nikipo.widgetoverlay.ui.page;

import com.nikipo.widgetoverlay.project.Project;
import com.nikipo.widgetoverlay.project.ProjectManager;
import com.nikipo.widgetoverlay.telemetry.parser.CsvField;
import com.nikipo.widgetoverlay.telemetry.parser.CsvMapping;
import com.nikipo.widgetoverlay.telemetry.parser.CsvTable;
import com.nikipo.widgetoverlay.ui.Navigable;
import com.nikipo.widgetoverlay.ui.UIOrchestrator;
import com.nikipo.widgetoverlay.ui.WizardStep;
import javafx.fxml.FXML;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;

import java.nio.file.Path;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;

import static com.nikipo.widgetoverlay.ui.control.FileDialogs.TELEMETRY;
import static com.nikipo.widgetoverlay.ui.control.FileDialogs.chooseFile;

public class TelemetrySelectorController implements Navigable {
    private UIOrchestrator orchestrator;
    /** Kept when loading fails, so that the user does not have to match everything again. */
    private CsvMapping lastMapping;

    @FXML
    private Label currentFileLabel;
    @FXML
    private Hyperlink keepLink;

    @FXML
    private void initialize() {
        Project project = ProjectManager.getInstance().getCurrentProject();
        lastMapping = project.getCsvMapping();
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
        if (file == null) {
            return;
        }
        if (file.toString().toLowerCase(Locale.ROOT).endsWith(".csv")) {
            AtomicReference<CsvTable> table = new AtomicReference<>();
            orchestrator.runInBackground("Cannot read the CSV file", () -> table.set(CsvTable.read(file)),
                    () -> matchColumns(file, table.get()));
        } else {
            load(file, null);
        }
    }

    private void matchColumns(Path file, CsvTable table) {
        CsvMapping initial = lastMapping != null && fits(lastMapping, table) ? lastMapping : table.suggest();
        new CsvMappingDialog(keepLink.getScene().getWindow(), table, initial).showAndWait().ifPresent(mapping -> {
            lastMapping = mapping;
            load(file, mapping);
        });
    }

    private static boolean fits(CsvMapping mapping, CsvTable table) {
        return Stream.of(CsvField.values()).map(mapping::get)
                .allMatch(column -> column == null || table.columns().contains(column.name()));
    }

    private void load(Path file, CsvMapping mapping) {
        orchestrator.runInBackground("Cannot load telemetry",
                () -> ProjectManager.getInstance().loadTelemetry(file, mapping),
                () -> orchestrator.show(WizardStep.OVERLAY));
    }

    @FXML
    private void onKeep() {
        orchestrator.show(WizardStep.OVERLAY);
    }
}
