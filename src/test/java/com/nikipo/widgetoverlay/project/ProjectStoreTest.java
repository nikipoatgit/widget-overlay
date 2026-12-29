package com.nikipo.widgetoverlay.project;

import com.nikipo.widgetoverlay.export.model.ExportSettings;
import com.nikipo.widgetoverlay.export.model.VideoCodec;
import com.nikipo.widgetoverlay.media.VideoInfo;
import com.nikipo.widgetoverlay.overlay.model.LogSync;
import com.nikipo.widgetoverlay.overlay.model.UnitSystem;
import com.nikipo.widgetoverlay.overlay.model.WidgetInstance;
import com.nikipo.widgetoverlay.telemetry.TelemetryCapability;
import com.nikipo.widgetoverlay.telemetry.parser.CsvField;
import com.nikipo.widgetoverlay.telemetry.parser.CsvMapping;
import com.nikipo.widgetoverlay.telemetry.parser.CsvMapping.Column;
import com.nikipo.widgetoverlay.telemetry.parser.CsvUnit;
import com.nikipo.widgetoverlay.telemetry.parser.ParserException;
import com.nikipo.widgetoverlay.util.AppVersion;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ProjectStoreTest {

    @TempDir
    Path directory;

    @Test
    void restoresEverythingThatWasSaved() throws IOException {
        Project project = new Project(Path.of("/videos/my flight.mp4"));
        project.setName("Test flight");
        project.setTelemetryFile(Path.of("/logs/flight 1.bin"));
        VideoInfo video = new VideoInfo(60);
        video.setStartSeconds(5);
        video.setEndSeconds(50);
        video.setMuted(true);
        video.setRotationDegrees(90);
        video.setContrast(120);
        project.setVideoInfo(video);
        WidgetInstance widget = new WidgetInstance("w1", TelemetryCapability.ALTITUDE);
        widget.setX(0.25);
        widget.setY(-0.5);
        widget.setVisible(false);
        widget.setStyle("text");
        widget.setProperty("size", 150.0);
        widget.setProperty("background", "#11223344");
        project.getOverlay().addTop(widget);
        LogSync sync = new LogSync(438, 1.25);
        project.getOverlay().setSync(sync);
        project.getOverlay().setUnitSystem(UnitSystem.IMPERIAL);
        project.getExport().setResolution(ExportSettings.Resolution.UHD);
        project.getExport().setCodec(VideoCodec.H265);
        Path file = directory.resolve("project.json");

        ProjectStore.save(project, file);
        Project loaded = ProjectStore.load(file);

        assertEquals(file, loaded.getFile());
        assertEquals("Test flight", loaded.getName());
        assertEquals(project.getVideoFile(), loaded.getVideoFile());
        assertEquals(project.getTelemetryFile(), loaded.getTelemetryFile());
        assertEquals(60, loaded.getVideoInfo().getDurationSeconds());
        assertEquals(5, loaded.getVideoInfo().getStartSeconds());
        assertEquals(50, loaded.getVideoInfo().getEndSeconds());
        assertTrue(loaded.getVideoInfo().isMuted());
        assertEquals(90, loaded.getVideoInfo().getRotationDegrees());
        assertEquals(120, loaded.getVideoInfo().getContrast());
        assertEquals(sync, loaded.getOverlay().getSync());
        assertEquals(UnitSystem.IMPERIAL, loaded.getOverlay().getUnitSystem());
        assertEquals(ExportSettings.Resolution.UHD, loaded.getExport().getResolution());
        assertEquals(VideoCodec.H265, loaded.getExport().getCodec());
        assertEquals(1, loaded.getOverlay().getWidgets().size());
        WidgetInstance loadedWidget = loaded.getOverlay().getWidgets().getFirst();
        assertEquals("w1", loadedWidget.getId());
        assertEquals(TelemetryCapability.ALTITUDE, loadedWidget.getCapability());
        assertEquals(0.25, loadedWidget.getX());
        assertEquals(-0.5, loadedWidget.getY(), "half outside the video");
        assertFalse(loadedWidget.isVisible());
        assertEquals("text", loadedWidget.getStyle());
        assertEquals(widget.getProperties(), loadedWidget.getProperties());
    }

    @Test
    void savesTheNewerWidgets() throws IOException {
        Project project = new Project(null);
        WidgetInstance widget = new WidgetInstance("w1", TelemetryCapability.RC_CHANNELS);
        widget.setStyle("hudChannels");
        widget.setProperty("label", "RECEIVER");
        project.getOverlay().getWidgets().add(widget);
        Path file = directory.resolve("project.json");
        ProjectStore.save(project, file);

        WidgetInstance opened = ProjectStore.load(file).getOverlay().getWidgets().getFirst();
        assertEquals(TelemetryCapability.RC_CHANNELS, opened.getCapability());
        assertEquals("hudChannels", opened.getStyle());
        assertEquals("RECEIVER", opened.getProperties().get("label"));
    }

    @Test
    void supportsProjectsWithoutVideo() throws IOException {
        Path file = directory.resolve("project.json");
        ProjectStore.save(new Project(null), file);

        assertNull(ProjectStore.load(file).getVideoFile());
    }

    @Test
    void rejectsFilesThatAreNotProjects() throws IOException {
        Path file = Files.writeString(directory.resolve("bad.json"), "not json");

        IOException error = assertThrows(IOException.class, () -> ProjectStore.load(file));
        assertEquals("This file is not a project of this app: bad.json", error.getMessage());
    }

    @Test
    void rejectsJsonOfOtherApps() throws IOException {
        for (String json : new String[]{"{\"version\": 1, \"mission\": {}}", "{\"overlay\": {}}", "{}", "null"}) {
            Path file = Files.writeString(directory.resolve("other.json"), json);

            IOException error = assertThrows(IOException.class, () -> ProjectStore.load(file), json);
            assertEquals("This file is not a project of this app: other.json", error.getMessage());
            assertEquals(json, Files.readString(file), "left as it was");
        }
    }

    @Test
    void refusesProjectsOfNewerVersions() throws IOException {
        Path file = Files.writeString(directory.resolve("newer.json"), """
                {"version": 99, "appVersion": "7.1.0", "somethingNew": true}""");

        IOException error = assertThrows(IOException.class, () -> ProjectStore.load(file));
        assertTrue(error.getMessage().contains("newer version of the app (7.1.0)"), error.getMessage());
        assertTrue(Files.readString(file).contains("somethingNew"), "left as it was");
    }

    @Test
    void remembersWhichAppWroteTheFile() throws IOException {
        Path file = directory.resolve("project.json");
        ProjectStore.save(new Project(null), file);
        assertTrue(Files.readString(file).contains("\"appVersion\" : \"" + AppVersion.CURRENT + "\""));
        assertTrue(AppVersion.CURRENT.matches("\\d+\\.\\d+\\.\\d+"), AppVersion.CURRENT);
    }

    @Test
    void failedSavingKeepsTheOldFile() throws IOException {
        Path file = directory.resolve("project.json");
        ProjectStore.save(new Project(null), file);
        String before = Files.readString(file);
        // Something in the way of the temporary file makes saving fail.
        Path obstacle = Files.createDirectory(directory.resolve("project.json.part"));
        Files.writeString(obstacle.resolve("content"), "");

        assertThrows(IOException.class, () -> ProjectStore.save(new Project(Path.of("other.mp4")), file));
        assertEquals(before, Files.readString(file));
    }

    @Test
    void openingRestoresTelemetryAndFailsCleanlyWhenAFileIsMissing() throws Exception {
        ProjectManager manager = ProjectManager.getInstance();
        Project project = new Project(null);
        project.setTelemetryFile(Path.of("src/test/resources/logs/arduplane.bin").toAbsolutePath());
        Path good = directory.resolve("good.json");
        ProjectStore.save(project, good);
        project.setTelemetryFile(directory.resolve("missing.bin"));
        Path broken = directory.resolve("broken.json");
        ProjectStore.save(project, broken);

        manager.openProject(good);
        Project opened = manager.getCurrentProject();

        assertEquals(913, opened.getTelemetry().roll.size());
        assertThrows(IOException.class, () -> manager.openProject(broken));
        assertSame(opened, manager.getCurrentProject());
    }

    @Test
    void savesChangesToTheFileTheProjectWasOpenedFrom() throws IOException {
        Path file = directory.resolve("renamed by the user.json");
        Project original = new Project(null);
        original.setName("flight video");
        ProjectStore.save(original, file);

        Project opened = ProjectStore.load(file);
        LogSync sync = LogSync.NONE.matching(1.234, 0);
        opened.getOverlay().setSync(sync);
        ProjectStore.saveChanges(opened);

        assertEquals(sync, ProjectStore.load(file).getOverlay().getSync());
        assertEquals("flight video", ProjectStore.load(file).getName());
        try (var files = Files.list(directory)) {
            assertEquals(1, files.count(), "no second file");
        }
    }

    @Test
    void doesNotSaveChangesOfAProjectWithoutAFile() throws IOException {
        Project project = new Project(null);
        ProjectStore.saveChanges(project);
        assertTrue(ProjectStore.hasUnsavedChanges(project));
    }

    @Test
    void noticesUnsavedChanges() throws IOException {
        Project project = new Project(null);
        assertTrue(ProjectStore.hasUnsavedChanges(project), "never saved");

        Path file = directory.resolve("project.json");
        ProjectStore.save(project, file);
        assertFalse(ProjectStore.hasUnsavedChanges(project));
        assertFalse(ProjectStore.hasUnsavedChanges(ProjectStore.load(file)));

        project.getOverlay().addTop(new WidgetInstance("w1", TelemetryCapability.HEADING));
        assertTrue(ProjectStore.hasUnsavedChanges(project));
    }

    @Test
    void convertsTheSyncOffsetOfVersion1Projects() throws Exception {
        Path log = Path.of("src/test/resources/logs/arduplane.bin").toAbsolutePath();
        Path file = Files.writeString(directory.resolve("old.json"), """
                {"version": 1, "telemetryFile": "%s", "overlay": {"syncOffsetMs": 440077}}"""
                .formatted(log.toString().replace('\\', '/')));

        ProjectManager.getInstance().openProject(file);

        // This log starts 438.077 s after boot.
        assertEquals(2, ProjectManager.getInstance().getCurrentProject().getOverlay().getSync().offsetSeconds(), 0.001);
    }

    @Test
    void keepsWidgetSettingsSavedBeforeStylesExisted() throws IOException {
        Path file = Files.writeString(directory.resolve("old.json"), """
                {"version": 2, "overlay": {"widgets": [{"id": "w1", "capability": "ALTITUDE", "x": 0.2, "y": 0.3,
                 "binding": {"scale": 2.0, "offset": 5.0, "unit": " km", "decimals": 3}}]}}""");

        WidgetInstance widget = ProjectStore.load(file).getOverlay().getWidgets().getFirst();

        assertEquals(0.2, widget.getX());
        assertEquals(Map.of("scale", 2.0, "offset", 5.0, "unit", " km", "decimals", 3),
                widget.getProperties());
    }

    @Test
    void opensProjectsSavedBeforeCsvColumnsCouldBeMatched() throws Exception {
        Path log = Files.writeString(directory.resolve("flight.csv"), "time,roll\n0,1\n1,2\n");
        Path file = Files.writeString(directory.resolve("old.json"), """
                {"version": 2, "appVersion": "1.0.0", "telemetryFile": "%s", "overlay": {"syncOffsetMs": 500}}"""
                .formatted(log.toString().replace('\\', '/')));

        ProjectManager.getInstance().openProject(file);
        Project opened = ProjectManager.getInstance().getCurrentProject();

        assertEquals(Project.CURRENT_VERSION, opened.getVersion());
        assertNull(opened.getCsvMapping());
        assertEquals(2, opened.getTelemetry().roll.size());
        assertEquals(new LogSync(0.5, 1), opened.getOverlay().getSync());
    }

    @Test
    void remembersTheColumnsOfACsvLog() throws Exception {
        Path log = Files.writeString(directory.resolve("flight.csv"), "t,height\n0,100\n");
        CsvMapping mapping = new CsvMapping();
        mapping.set(CsvField.TIME, new Column("t", CsvUnit.SECONDS));
        mapping.set(CsvField.ALTITUDE, new Column("height", CsvUnit.FEET));
        ProjectManager manager = ProjectManager.getInstance();
        manager.newProjectWithoutVideo();
        manager.loadTelemetry(log, mapping);
        Path file = directory.resolve("project.json");
        ProjectStore.save(manager.getCurrentProject(), file);

        manager.openProject(file);
        Project opened = manager.getCurrentProject();

        assertEquals(new Column("height", CsvUnit.FEET), opened.getCsvMapping().get(CsvField.ALTITUDE));
        assertNull(opened.getCsvMapping().get(CsvField.ROLL));
        assertEquals(30.48f, opened.getTelemetry().altitude.latest());
        assertFalse(ProjectStore.hasUnsavedChanges(opened));

        CsvMapping other = new CsvMapping();
        other.set(CsvField.TIME, new Column("t", CsvUnit.SECONDS));
        other.set(CsvField.ALTITUDE, new Column("height", CsvUnit.METERS));
        manager.loadTelemetry(log, other);
        assertTrue(ProjectStore.hasUnsavedChanges(opened));

        CsvMapping wrong = new CsvMapping();
        wrong.set(CsvField.TIME, new Column("missing", CsvUnit.SECONDS));
        assertThrows(ParserException.class, () -> manager.loadTelemetry(log, wrong));
        assertSame(other, opened.getCsvMapping(), "left as it was");
        assertEquals(100f, opened.getTelemetry().altitude.latest());
    }
}
