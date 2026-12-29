package com.nikipo.widgetoverlay.project;

import com.nikipo.widgetoverlay.media.VideoEngine;
import com.nikipo.widgetoverlay.media.VideoInfo;
import com.nikipo.widgetoverlay.overlay.model.LogSync;
import com.nikipo.widgetoverlay.overlay.model.OverlayDocument;
import com.nikipo.widgetoverlay.telemetry.parser.CsvMapping;
import com.nikipo.widgetoverlay.telemetry.parser.ParserException;
import com.nikipo.widgetoverlay.telemetry.parser.TelemetryLoader;
import org.bytedeco.javacv.FFmpegFrameGrabber;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Path;

import static com.nikipo.widgetoverlay.util.FileUtility.requireReadableFile;

/**
 * Holds the current project and the video opened for it. Loading methods are
 * slow and may run in the background, but never while a page plays the video.
 * If loading fails, the current project stays as it was.
 */
public final class ProjectManager {
    private static final Logger logger = LoggerFactory.getLogger(ProjectManager.class);
    private static final ProjectManager INSTANCE = new ProjectManager();

    private Project currentProject;
    private VideoEngine videoEngine;

    private ProjectManager() {
    }

    public static ProjectManager getInstance() {
        return INSTANCE;
    }

    public Project getCurrentProject() {
        return currentProject;
    }

    /** Returns null when the project has no video. */
    public VideoEngine getVideoEngine() {
        return videoEngine;
    }

    public void newProjectWithoutVideo() {
        setCurrent(new Project(null), null);
    }

    /** Sets the current project's video, or starts a new project with it. */
    public void loadVideo(Path file) throws IOException {
        VideoEngine engine = openVideo(file);
        Project project = currentProject;
        if (project == null) {
            project = new Project(file);
        } else {
            project.setVideoFile(file);
            project.getOverlay().setSync(LogSync.NONE);
        }
        VideoInfo info = new VideoInfo(engine.getDuration());
        info.setRotationDegrees(engine.getRotationDegrees());
        project.setVideoInfo(info);
        setCurrent(project, engine);
    }

    /** @param mapping the columns of a CSV file, null for other formats */
    public void loadTelemetry(Path file, CsvMapping mapping) throws IOException, ParserException {
        loadTelemetry(currentProject, file, mapping);
        currentProject.getOverlay().setSync(LogSync.NONE);
    }

    public void openProject(Path file) throws IOException, ParserException {
        Project project = ProjectStore.load(file);
        if (project.getTelemetryFile() != null) {
            loadTelemetry(project, project.getTelemetryFile(), project.getCsvMapping());
        }
        upgrade(project);
        setCurrent(project, project.getVideoFile() == null ? null : openVideo(project.getVideoFile()));
        logger.info("Opened project {}", file);
    }

    public void closeProject() {
        setCurrent(null, null);
    }

    private static void loadTelemetry(Project project, Path file, CsvMapping mapping)
            throws IOException, ParserException {
        requireReadableFile(file);
        project.setTelemetry(TelemetryLoader.load(file, mapping));
        project.setTelemetryFile(file);
        project.setCsvMapping(mapping);
    }

    /** Version 1 counted the sync offset from the autopilot's boot, not from the start of the log. */
    private static void upgrade(Project project) {
        OverlayDocument overlay = project.getOverlay();
        double offset = overlay.getSync().offsetSeconds();
        if (project.getVersion() < 2 && project.getTelemetry() != null && offset != 0) {
            overlay.setSync(overlay.getSync()
                    .matching(offset - project.getTelemetry().getStartTimeUs() / 1_000_000.0, 0));
        }
        project.setVersion(Project.CURRENT_VERSION);
    }

    private void setCurrent(Project project, VideoEngine engine) {
        if (videoEngine != null) {
            videoEngine.close();
        }
        videoEngine = engine;
        currentProject = project;
    }

    private static VideoEngine openVideo(Path file) throws IOException {
        requireReadableFile(file);
        try {
            VideoEngine engine = new VideoEngine(file);
            logger.info("Opened {}: {} s, {} pixels high, {} pictures per second", file,
                    Math.round(engine.getDuration()), engine.getSourceHeight(), engine.getFPS());
            return engine;
        } catch (FFmpegFrameGrabber.Exception e) {
            throw new IOException("This video cannot be played: " + file.getFileName(), e);
        }
    }
}
