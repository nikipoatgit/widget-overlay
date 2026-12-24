package com.nikipo.widgetoverlay.project;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.deser.std.FromStringDeserializer;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;

import static com.nikipo.widgetoverlay.util.FileUtility.requireReadableFile;

/** Reads and writes project files. */
public final class ProjectStore {

    private static final ObjectMapper MAPPER = new ObjectMapper()
            .enable(SerializationFeature.INDENT_OUTPUT)
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .registerModule(plainPaths());

    private ProjectStore() {
    }

    public static void save(Project project, Path file) throws IOException {
        byte[] json = MAPPER.writeValueAsBytes(project);
        // Replaced in one step, so a crash or a full disk cannot damage the last good version.
        Path unfinished = file.resolveSibling(file.getFileName() + ".part");
        try {
            Files.write(unfinished, json);
            Files.move(unfinished, file, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(unfinished);
        }
        project.setFile(file);
        project.setSavedContent(json);
    }

    public static Project load(Path file) throws IOException {
        requireReadableFile(file);
        Project project = read(file);
        project.setFile(file);
        // Serialized again, because the file may come from an older version.
        project.setSavedContent(MAPPER.writeValueAsBytes(project));
        return project;
    }

    private static Project read(Path file) throws IOException {
        try {
            JsonNode json = MAPPER.readTree(file.toFile());
            // Opening it anyway would lose everything that this version does not know.
            if (json.path("version").asInt() > Project.CURRENT_VERSION) {
                throw new IOException("This project was saved with a newer version of the app ("
                        + json.path("appVersion").asText() + "). Update the app to open it.");
            }
            // Any other JSON file would open as an empty project, and saving would replace its content.
            if (!json.path("version").isInt() || !json.path("overlay").isObject()) {
                throw notAProject(file, null);
            }
            return MAPPER.treeToValue(json, Project.class);
        } catch (JsonProcessingException e) {
            throw notAProject(file, e);
        }
    }

    private static IOException notAProject(Path file, Exception cause) {
        return new IOException("This file is not a project of this app: " + file.getFileName(), cause);
    }

    /** Updates the project's own file. Does nothing if the project was never saved. */
    public static void saveChanges(Project project) throws IOException {
        if (project.getFile() != null && hasUnsavedChanges(project)) {
            save(project, project.getFile());
        }
    }

    public static boolean hasUnsavedChanges(Project project) {
        try {
            return !Arrays.equals(project.getSavedContent(), MAPPER.writeValueAsBytes(project));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("The project cannot be saved", e);
        }
    }

    /** Stores paths as plain text instead of Jackson's default file:// URIs. */
    private static SimpleModule plainPaths() {
        return new SimpleModule()
                .addSerializer(Path.class, ToStringSerializer.instance)
                .addDeserializer(Path.class, new FromStringDeserializer<Path>(Path.class) {
                    @Override
                    protected Path _deserialize(String value, DeserializationContext context) {
                        return Path.of(value);
                    }
                });
    }
}
