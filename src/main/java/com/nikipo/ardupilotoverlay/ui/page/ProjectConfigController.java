package com.nikipo.ardupilotoverlay.ui.page;

import com.nikipo.ardupilotoverlay.media.VideoEngine;
import com.nikipo.ardupilotoverlay.media.VideoInfo;
import com.nikipo.ardupilotoverlay.media.VideoPlayer;
import com.nikipo.ardupilotoverlay.project.Project;
import com.nikipo.ardupilotoverlay.project.ProjectManager;
import com.nikipo.ardupilotoverlay.ui.Navigable;
import com.nikipo.ardupilotoverlay.ui.UIOrchestrator;
import com.nikipo.ardupilotoverlay.ui.WizardStep;
import com.nikipo.ardupilotoverlay.ui.control.Dialogs;
import com.nikipo.ardupilotoverlay.ui.control.PlayerButtons;
import com.nikipo.ardupilotoverlay.ui.control.TimelineSlider;
import com.nikipo.ardupilotoverlay.ui.control.VideoStage;
import javafx.beans.binding.Bindings;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;

import java.util.List;

/** The project page: name, trim points, and picture settings. */
public class ProjectConfigController implements Navigable {

    private final Project project = ProjectManager.getInstance().getCurrentProject();
    private final VideoInfo videoInfo = project.getVideoInfo();
    private UIOrchestrator orchestrator;
    /** Null when the project has no video. */
    private VideoPlayer player;

    @FXML
    private SplitPane mainSplitPane;
    @FXML
    private VideoStage videoStage;
    @FXML
    private Label previewMessageLabel;

    @FXML
    private VBox timelineBox;
    @FXML
    private Label currentTimeLabel;
    @FXML
    private Label durationLabel;
    @FXML
    private TimelineSlider timeline;
    @FXML
    private Label hoverTimeLabel;
    @FXML
    private Pane trimBar;
    @FXML
    private Rectangle trimRange;
    @FXML
    private Label trimLabel;
    @FXML
    private HBox playerButtons;

    @FXML
    private TextField projectNameField;
    @FXML
    private Slider videoRotationSlider;
    @FXML
    private Slider videoOpacitySlider;
    @FXML
    private Slider brightnessSlider;
    @FXML
    private Slider contrastSlider;
    @FXML
    private Slider saturationSlider;
    @FXML
    private Slider temperatureSlider;
    @FXML
    private Slider tintSlider;

    @Override
    public void setOrchestrator(UIOrchestrator orchestrator) {
        this.orchestrator = orchestrator;
    }

    @Override
    public void close() {
        if (player != null) {
            player.dispose();
        }
    }

    @FXML
    private void initialize() {
        projectNameField.setText(project.getName());
        projectNameField.textProperty().addListener((observable, oldValue, name) -> project.setName(name));
        initializePictureSettings();

        VideoEngine engine = ProjectManager.getInstance().getVideoEngine();
        previewMessageLabel.setVisible(engine == null);
        timelineBox.setDisable(engine == null);
        if (engine != null) {
            videoStage.setMediaAspect(engine.getSourceAspect());
            initializePlayer(engine);
        }
        trimBar.widthProperty().addListener(observable -> updateTrim());
        updateTrim();
    }

    private void initializePlayer(VideoEngine engine) {
        player = new VideoPlayer(engine, 0, engine.getDuration(), videoStage::showFrame,
                error -> Dialogs.showError("Video playback failed", error.getMessage()));
        playerButtons.getChildren().addFirst(PlayerButtons.play(player));
        playerButtons.getChildren().add(PlayerButtons.mute(player, videoInfo));
        timeline.attach(player);
        timeline.setOnMouseMoved(this::showHoverTime);
        timeline.setOnMouseDragged(this::showHoverTime);
        timeline.setOnMouseExited(event -> hoverTimeLabel.setVisible(false));
        currentTimeLabel.textProperty().bind(Bindings.createStringBinding(
                () -> TimelineSlider.format(player.getCurrentTime()), player.currentTimeProperty()));
        durationLabel.setText(TimelineSlider.format(player.getEnd()));
        mainSplitPane.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.SPACE) {
                player.togglePlayPause();
                event.consume();
            }
        });
    }

    private void initializePictureSettings() {
        // Load the saved values before listening: each change stores all the
        // sliders, which would overwrite settings that are not loaded yet.
        showSettings(videoInfo);
        for (Slider slider : List.of(videoRotationSlider, videoOpacitySlider, brightnessSlider,
                contrastSlider, saturationSlider, temperatureSlider, tintSlider)) {
            slider.valueProperty().addListener((observable, oldValue, newValue) -> storeSettings());
        }
        videoStage.apply(videoInfo);
    }

    private void showSettings(VideoInfo info) {
        videoRotationSlider.setValue(info.getRotationDegrees());
        videoOpacitySlider.setValue(info.getOpacityPercent());
        brightnessSlider.setValue(info.getBrightness());
        contrastSlider.setValue(info.getContrast());
        saturationSlider.setValue(info.getSaturation());
        temperatureSlider.setValue(info.getTemperature());
        tintSlider.setValue(info.getTint());
    }

    private void storeSettings() {
        videoInfo.setRotationDegrees(videoRotationSlider.getValue());
        videoInfo.setOpacityPercent(videoOpacitySlider.getValue());
        videoInfo.setBrightness(brightnessSlider.getValue());
        videoInfo.setContrast(contrastSlider.getValue());
        videoInfo.setSaturation(saturationSlider.getValue());
        videoInfo.setTemperature(temperatureSlider.getValue());
        videoInfo.setTint(tintSlider.getValue());
        videoStage.apply(videoInfo);
    }

    @FXML
    private void onReset() {
        VideoInfo defaults = new VideoInfo(0);
        VideoEngine engine = ProjectManager.getInstance().getVideoEngine();
        if (engine != null) {
            defaults.setRotationDegrees(engine.getRotationDegrees());
        }
        showSettings(defaults);
    }

    @FXML
    private void onStepBack() {
        player.stepFrames(-1);
    }

    @FXML
    private void onStepForward() {
        player.stepFrames(1);
    }

    @FXML
    private void onSetStart() {
        videoInfo.setStartSeconds(player.getCurrentTime());
        updateTrim();
    }

    @FXML
    private void onSetEnd() {
        videoInfo.setEndSeconds(player.getCurrentTime());
        updateTrim();
    }

    @FXML
    private void onGoToStart() {
        player.seek(videoInfo.getStartSeconds());
    }

    @FXML
    private void onGoToEnd() {
        player.seek(videoInfo.getEndSeconds());
    }

    @FXML
    private void onNext() {
        orchestrator.show(WizardStep.TELEMETRY);
    }

    private void updateTrim() {
        double pixelsPerSecond = trimBar.getWidth() / Math.max(0.001, videoInfo.getDurationSeconds());
        trimRange.setX(videoInfo.getStartSeconds() * pixelsPerSecond);
        trimRange.setWidth((videoInfo.getEndSeconds() - videoInfo.getStartSeconds()) * pixelsPerSecond);
        trimLabel.setText("Start " + TimelineSlider.format(videoInfo.getStartSeconds())
                + "   End " + TimelineSlider.format(videoInfo.getEndSeconds()));
    }

    private void showHoverTime(MouseEvent event) {
        double fraction = Math.max(0, Math.min(1, event.getX() / timeline.getWidth()));
        hoverTimeLabel.setText(TimelineSlider.format(fraction * player.getEnd()));
        hoverTimeLabel.setTranslateX(event.getX() - hoverTimeLabel.getWidth() / 2.0);
        hoverTimeLabel.setTranslateY(-22);
        hoverTimeLabel.setVisible(true);
    }
}
