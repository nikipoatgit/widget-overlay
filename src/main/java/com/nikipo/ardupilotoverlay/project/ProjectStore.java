package com.nikipo.ardupilotoverlay.project;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.deser.std.FromStringDeserializer;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

/** Reads and writes project files. */
public final class ProjectStore {

    private static final ObjectMapper MAPPER = new ObjectMapper()
            .enable(SerializationFeature.INDENT_OUTPUT)
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .registerModule(plainPaths());

    private ProjectStore() {
    }

    public static void save(Project project, Path file) throws IOException {
        // Serialize fully before touching the file, so a failure cannot leave
        // a half-written project behind.
        byte[] json = MAPPER.writeValueAsBytes(project);
        Files.write(file, json);
        project.setFile(file);
        project.setSavedContent(json);
    }

    public static Project load(Path file) throws IOException {
        Project project = MAPPER.readValue(file.toFile(), Project.class);
        project.setFile(file);
        // Serialized again, because the file may come from an older version.
        project.setSavedContent(MAPPER.writeValueAsBytes(project));
        return project;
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
