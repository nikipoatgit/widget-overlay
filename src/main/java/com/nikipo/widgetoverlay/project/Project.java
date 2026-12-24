package com.nikipo.widgetoverlay.project;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.nikipo.widgetoverlay.export.model.ExportSettings;
import com.nikipo.widgetoverlay.media.VideoInfo;
import com.nikipo.widgetoverlay.overlay.model.OverlayDocument;
import com.nikipo.widgetoverlay.telemetry.Telemetry;
import com.nikipo.widgetoverlay.telemetry.parser.CsvMapping;
import com.nikipo.widgetoverlay.util.AppVersion;

import java.nio.file.Path;

import static com.nikipo.widgetoverlay.util.FileUtility.getFileNameWithoutExtension;

/** Everything the user has set up. Saved as JSON by {@link ProjectStore}. */
@JsonPropertyOrder({"version", "appVersion", "name", "videoFile", "telemetryFile", "csvMapping", "videoInfo",
        "overlay", "export"})
public class Project {

    /** Raised with every change of the project file, see docs/releasing.md. */
    static final int CURRENT_VERSION = 3;

    private int version = CURRENT_VERSION;
    private String name;
    private Path videoFile;
    private Path telemetryFile;
    private CsvMapping csvMapping;
    private VideoInfo videoInfo = new VideoInfo(0.0);
    private OverlayDocument overlay = new OverlayDocument();
    private ExportSettings export = new ExportSettings();

    // Runtime state, rebuilt when a project is opened.
    private Path file;
    private Telemetry telemetry;
    private byte[] savedContent;

    private Project() {
    }

    /** @param videoFile the flight video, or null when the user skips it */
    public Project(Path videoFile) {
        this.videoFile = videoFile;
        this.name = videoFile == null ? "Untitled" : getFileNameWithoutExtension(videoFile);
    }

    /** Format version, so later releases can recognise older project files. */
    public int getVersion() {
        return version;
    }

    public void setVersion(int version) {
        this.version = version;
    }

    /** The app that wrote the file. Only for people and error messages; {@link #getVersion} decides. */
    @JsonProperty
    public String getAppVersion() {
        return AppVersion.CURRENT;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Path getVideoFile() {
        return videoFile;
    }

    public void setVideoFile(Path videoFile) {
        this.videoFile = videoFile;
    }

    public Path getTelemetryFile() {
        return telemetryFile;
    }

    public void setTelemetryFile(Path telemetryFile) {
        this.telemetryFile = telemetryFile;
    }

    /** The columns of a CSV log, or null for other logs and for projects saved before the user could match them. */
    public CsvMapping getCsvMapping() {
        return csvMapping;
    }

    public void setCsvMapping(CsvMapping csvMapping) {
        this.csvMapping = csvMapping;
    }

    public VideoInfo getVideoInfo() {
        return videoInfo;
    }

    public void setVideoInfo(VideoInfo videoInfo) {
        this.videoInfo = videoInfo;
    }

    public OverlayDocument getOverlay() {
        return overlay;
    }

    public void setOverlay(OverlayDocument overlay) {
        this.overlay = overlay;
    }

    public ExportSettings getExport() {
        return export;
    }

    public void setExport(ExportSettings export) {
        this.export = export;
    }

    /** Where the project was last saved, or null if it never was. */
    @JsonIgnore
    public Path getFile() {
        return file;
    }

    public void setFile(Path file) {
        this.file = file;
    }

    @JsonIgnore
    public Telemetry getTelemetry() {
        return telemetry;
    }

    public void setTelemetry(Telemetry telemetry) {
        this.telemetry = telemetry;
    }

    /** The JSON last read from or written to {@link #getFile()}, or null. */
    @JsonIgnore
    byte[] getSavedContent() {
        return savedContent;
    }

    void setSavedContent(byte[] savedContent) {
        this.savedContent = savedContent;
    }
}
