package com.nikipo.widgetoverlay.update;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nikipo.widgetoverlay.overlay.WidgetLibrary;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Checks the folder "widgets", from which the apps of all users download. */
class PublishedWidgetsTest {

    private static final Path FOLDER = Path.of("widgets");

    @TempDir
    private Path temporary;

    @Test
    void everyEntryOfTheListIsCorrect() throws IOException {
        ObjectMapper mapper = new ObjectMapper();
        JsonNode list = mapper.readTree(FOLDER.resolve("index.json").toFile());
        assertEquals(1, list.path("format").asInt());
        assertTrue(list.path("widgets").isArray());
        Set<String> ids = new HashSet<>();
        for (JsonNode entry : list.path("widgets")) {
            String id = entry.path("id").asText();
            int version = entry.path("version").asInt();
            assertTrue(id.matches("[a-z][A-Za-z0-9]{0,63}"), id);
            assertTrue(ids.add(id), id + " is in the list twice");
            assertEquals(id + "-" + version + ".json", entry.path("file").asText());
            byte[] content = Files.readAllBytes(FOLDER.resolve(entry.path("file").asText()));
            assertTrue(content.length <= WidgetDownload.MAX_WIDGET_BYTES, id + " is too large");
            assertEquals(WidgetDownload.sha256(content), entry.path("sha256").asText(), id);
            JsonNode widget = mapper.readTree(content);
            for (String field : List.of("id", "name", "version", "format", "kinds")) {
                assertEquals(widget.path(field), entry.path(field), id + ": " + field);
            }
            new WidgetLibrary(temporary).save(id, version, content);
        }
    }
}
