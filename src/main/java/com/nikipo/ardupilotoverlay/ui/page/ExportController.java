package com.nikipo.ardupilotoverlay.ui.page;

import com.nikipo.ardupilotoverlay.export.Exporter;
import com.nikipo.ardupilotoverlay.export.model.ExportSettings;
import com.nikipo.ardupilotoverlay.export.model.ExportSettings.Quality;
import com.nikipo.ardupilotoverlay.export.model.ExportSettings.Resolution;
import com.nikipo.ardupilotoverlay.export.model.FileFormat;
import com.nikipo.ardupilotoverlay.export.model.OutputFormat;
import com.nikipo.ardupilotoverlay.export.model.Processor;
import com.nikipo.ardupilotoverlay.export.model.VideoCodec;
import com.nikipo.ardupilotoverlay.media.VideoEngine;
import com.nikipo.ardupilotoverlay.project.Project;
import com.nikipo.ardupilotoverlay.project.ProjectManager;
import com.nikipo.ardupilotoverlay.ui.Navigable;
import com.nikipo.ardupilotoverlay.ui.UIOrchestrator;
import com.nikipo.ardupilotoverlay.ui.control.Dialogs;
import com.nikipo.ardupilotoverlay.ui.control.NumberSpinner;
import com.nikipo.ardupilotoverlay.ui.control.TimelineSlider;
import com.nikipo.ardupilotoverlay.ui.control.FileDialogs;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import javafx.util.StringConverter;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Collectors;

/** The export page: the settings of the exported video. They are kept in the project. */
public class ExportController implements Navigable {

    private final Project project = ProjectManager.getInstance().getCurrentProject();
    private final ExportSettings settings = project.getExport();
    private final VideoEngine video = ProjectManager.getInstance().getVideoEngine();
    private final NumberSpinner bitrate = new NumberSpinner(0.5, 400, 8, 1);
    /** True while the page itself changes a control, which must not count as a choice of the user. */
    private boolean refreshing;

    @FXML
    private GridPane videoGrid;
    @FXML
    private ComboBox<Resolution> resolutionBox;
    @FXML
    private ComboBox<Double> frameRateBox;
    @FXML
    private ComboBox<Quality> qualityBox;
    @FXML
    private ComboBox<FileFormat> formatBox;
    @FXML
    private ComboBox<VideoCodec> codecBox;
    @FXML
    private ComboBox<Processor> processorBox;
    @FXML
    private Label driverHint;
    @FXML
    private Label audioLabel;
    @FXML
    private ComboBox<Integer> audioBox;
    @FXML
    private Label summaryLabel;

    @Override
    public void setOrchestrator(UIOrchestrator orchestrator) {
    }

    @FXML
    private void initialize() {
        bitrate.setMaxWidth(Double.MAX_VALUE);
        videoGrid.add(bitrate, 1, 3);

        List<Resolution> resolutions = new ArrayList<>(List.of(Resolution.values()));
        if (video == null) {
            resolutions.remove(Resolution.SOURCE);
            if (settings.getResolution() == Resolution.SOURCE) {
                settings.setResolution(Resolution.FULL_HD);
            }
        }
        setUp(resolutionBox, resolutions, settings.getResolution(), Resolution::toString, settings::setResolution);
        setUp(frameRateBox, List.of(0.0, 24.0, 25.0, 30.0, 50.0, 60.0, 90.0, 120.0, 144.0), settings.getFrameRate(),
                rate -> rate > 0 ? number(rate) + " fps" : video == null ? "Automatic (30 fps)"
                        : "Same as video (" + number(video.getFPS()) + " fps)",
                settings::setFrameRate);
        setUp(qualityBox, List.of(Quality.values()), settings.getQuality(), Quality::toString, settings::setQuality);
        setUp(formatBox, List.of(FileFormat.values()), settings.getFormat(), FileFormat::toString, format -> {
            settings.setFormat(format);
            showCodecs();
        });
        setUp(codecBox, List.of(), null, VideoCodec::toString, codec -> {
            settings.setCodec(codec);
            showProcessors();
        });
        setUp(processorBox, List.of(), null, Processor::toString, settings::setProcessor);
        setUp(audioBox, List.of(128, 192, 256, 320), settings.getAudioKbps(), rate -> rate + " kbit/s",
                settings::setAudioKbps);
        audioBox.setDisable(video == null || project.getVideoInfo().isMuted());
        bitrate.valueProperty().addListener((observable, old, value) -> {
            if (!refreshing) {
                settings.setCustomMbps(value);
                settings.setQuality(Quality.CUSTOM);
                refresh();
            }
        });
        showCodecs();
        refresh();
    }

    private <T> void setUp(ComboBox<T> box, List<T> choices, T value, Function<T, String> name, Consumer<T> store) {
        box.setConverter(new StringConverter<>() {
            @Override
            public String toString(T choice) {
                return choice == null ? "" : name.apply(choice);
            }

            @Override
            public T fromString(String text) {
                throw new UnsupportedOperationException();
            }
        });
        box.getItems().setAll(choices);
        box.setValue(value);
        box.valueProperty().addListener((observable, old, choice) -> {
            if (!refreshing && choice != null) {
                store.accept(choice);
                refresh();
            }
        });
    }

    /** Shows what follows from the settings. */
    private void refresh() {
        Exporter exporter = new Exporter(project, video);
        OutputFormat output = exporter.output();
        refreshing = true;
        qualityBox.setValue(settings.getQuality());
        bitrate.getValueFactory().setValue(output.videoBitrate() / 1e6);
        refreshing = false;
        audioLabel.setText("Quality (" + settings.getFormat().audioName() + ")");
        double bits = output.videoBitrate() + (audioBox.isDisabled() ? 0 : settings.getAudioKbps() * 1000.0);
        summaryLabel.setText(output.width() + " × " + output.height() + ",  " + number(output.frameRate()) + " fps,  "
                + TimelineSlider.format(exporter.lengthSeconds()) + ",  about "
                + size(bits * exporter.lengthSeconds() / 8));
    }

    private void showCodecs() {
        List<VideoCodec> codecs = settings.getFormat().codecs();
        if (!codecs.contains(settings.getCodec())) {
            settings.setCodec(codecs.getFirst());
        }
        refreshing = true;
        codecBox.getItems().setAll(codecs);
        codecBox.setValue(settings.getCodec());
        refreshing = false;
        showProcessors();
    }

    /** Offers only what works on this computer. Trying the graphics cards takes a moment. */
    private void showProcessors() {
        VideoCodec codec = settings.getCodec();
        showProcessors(List.of(Processor.CPU));
        Thread test = new Thread(() -> {
            List<Processor> available = Exporter.availableProcessors(codec);
            List<Processor> withoutDriver = Exporter.processorsWithoutDriver();
            Platform.runLater(() -> {
                if (codec == settings.getCodec()) {
                    showProcessors(available);
                    showDriverHint(withoutDriver);
                }
            });
        }, "encoder-test");
        test.setDaemon(true);
        test.start();
    }

    private void showProcessors(List<Processor> available) {
        List<Processor> choices = new ArrayList<>(List.of(Processor.AUTO));
        choices.addAll(available);
        refreshing = true;
        processorBox.getItems().setAll(choices);
        processorBox.setValue(choices.contains(settings.getProcessor()) ? settings.getProcessor() : Processor.AUTO);
        refreshing = false;
    }

    private void showDriverHint(List<Processor> withoutDriver) {
        driverHint.setText(withoutDriver.stream().map(processor -> processor == Processor.INTEL
                ? "Intel graphics found. To use them, install the package intel-media-va-driver."
                : "AMD graphics found. To use them, install the package mesa-va-drivers.")
                .collect(Collectors.joining("\n")));
        driverHint.setVisible(!withoutDriver.isEmpty());
        driverHint.setManaged(!withoutDriver.isEmpty());
    }

    @FXML
    private void onExport() {
        Window window = summaryLabel.getScene().getWindow();
        String extension = "." + settings.getFormat().extension();
        Path file = FileDialogs.chooseSaveFile(window, "Export Video",
                new FileChooser.ExtensionFilter("Exported Video", "*" + extension),
                project.getName() + " overlay" + extension);
        if (file == null) {
            return;
        }
        if (!file.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(extension)) {
            file = file.resolveSibling(file.getFileName() + extension);
            // The system only asked about the name without the extension.
            if (Files.exists(file)) {
                Dialogs.showError("File already exists", "Choose another name than " + file.getFileName() + ".");
                return;
            }
        }
        new ExportDialog(window, new Exporter(project, video), file).show();
    }

    private static String number(double value) {
        return value == Math.rint(value) ? String.valueOf((long) value) : String.format(Locale.ROOT, "%.2f", value);
    }

    private static String size(double bytes) {
        return bytes >= 1e9 ? String.format(Locale.ROOT, "%.1f GB", bytes / 1e9)
                : Math.max(1, Math.round(bytes / 1e6)) + " MB";
    }
}
