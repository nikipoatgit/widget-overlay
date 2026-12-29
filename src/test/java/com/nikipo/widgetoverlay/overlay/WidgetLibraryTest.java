package com.nikipo.widgetoverlay.overlay;

import com.nikipo.widgetoverlay.overlay.model.OverlayDocument;
import com.nikipo.widgetoverlay.overlay.model.WidgetInstance;
import com.nikipo.widgetoverlay.overlay.widget.WidgetStyle;
import com.nikipo.widgetoverlay.telemetry.TelemetryCapability;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

import static com.nikipo.widgetoverlay.telemetry.TelemetryCapability.GROUND_SPEED;
import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Timeout(60)
class WidgetLibraryTest {

    private static final String BUILT_IN = "arcSide";

    @TempDir
    private Path temporary;
    private Path folder;
    private WidgetLibrary library;

    @BeforeEach
    void createLibrary() {
        // Is created when the first widget is saved.
        folder = temporary.resolve("widgets");
        library = new WidgetLibrary(folder);
    }

    @Test
    void aNewWidgetComesAfterTheOthersOfItsCategory() throws IOException {
        List<WidgetStyle> before = new WidgetRegistry(library).get(GROUND_SPEED).styles();
        library.save("fresh", 1, widget("fresh", 1));
        library.load();

        List<WidgetStyle> after = new WidgetRegistry(library).get(GROUND_SPEED).styles();

        assertEquals(before.size() + 1, after.size());
        assertEquals(before.getFirst().id(), after.getFirst().id());
        WidgetStyle added = after.stream().filter(style -> style.id().equals("fresh")).findFirst().orElseThrow();
        assertEquals(added.category(), after.get(after.indexOf(added) - 1).category());
        assertTrue(after.indexOf(added) == after.size() - 1
                || after.get(after.indexOf(added) + 1).category() != added.category());
    }

    @Test
    void aNewerWidgetTakesThePlaceOfTheBuiltInOne() throws IOException {
        WidgetRegistry registry = new WidgetRegistry(library);
        List<String> ids = ids(registry);
        library.save(BUILT_IN, 9, widget(BUILT_IN, 9));
        library.load();
        assertFalse(name(registry).endsWith("9"), "changed before the refresh");

        registry.refresh();

        assertEquals(ids, ids(registry));
        assertTrue(name(registry).endsWith("9"));
    }

    @Test
    void wantsOnlyNewerVersionsInAKnownFormat() throws IOException {
        library.save("fresh", 3, widget("fresh", 3));
        library.load();

        assertTrue(library.wants("other", 1, 1));
        assertTrue(library.wants("fresh", 4, 1));
        assertFalse(library.wants("fresh", 3, 1));
        assertFalse(library.wants("other", 1, 2));
        assertFalse(library.wants(BUILT_IN, 1, 1));
        assertTrue(library.wants(BUILT_IN, 9, 1));
    }

    @Test
    void aFailedUpdateKeepsTheOldFile() throws IOException {
        library.save("fresh", 1, widget("fresh", 1));

        assertThrows(IllegalArgumentException.class, () -> library.save("fresh", 2, "{".getBytes(UTF_8)));
        assertThrows(IllegalArgumentException.class, () -> library.save("fresh", 2, widget("fresh", 3)));
        assertThrows(IllegalArgumentException.class, () -> library.save("fresh", 2, widget("other", 2)));

        library.load();
        assertEquals(1, library.widgets().get("fresh").version());
        try (var files = Files.list(folder)) {
            assertEquals(1, files.count(), "temporary files are left");
        }
    }

    @Test
    void skipsFilesThatWereDamagedLater() throws IOException {
        library.save("fresh", 1, widget("fresh", 1));
        library.save(BUILT_IN, 9, widget(BUILT_IN, 9));
        Files.writeString(folder.resolve(BUILT_IN + ".json"), "{\"format\": 1");

        library.load();

        assertEquals(List.of("fresh"), List.copyOf(library.widgets().keySet()));
        assertTrue(ids(new WidgetRegistry(library)).contains(BUILT_IN));
    }

    @Test
    void theBuiltInWidgetIsUsedWhenItIsNotOlder() throws IOException {
        library.save(BUILT_IN, 1, widget(BUILT_IN, 1));

        library.load();

        assertTrue(library.widgets().isEmpty());
    }

    @Test
    void namesTheMissingStylesOfAProjectAndKeepsThem() {
        OverlayDocument overlay = new OverlayDocument();
        for (String style : new String[]{"gone", "gone", BUILT_IN, null}) {
            WidgetInstance widget = new WidgetInstance("id", GROUND_SPEED);
            widget.setStyle(style);
            overlay.getWidgets().add(widget);
        }

        assertEquals(List.of("gone"), new WidgetRegistry(library).missingStyles(overlay));
        assertEquals("gone", overlay.getWidgets().getFirst().getStyle());
    }

    private static List<String> ids(WidgetRegistry registry) {
        return registry.get(TelemetryCapability.GROUND_SPEED).styles().stream().map(WidgetStyle::id).toList();
    }

    private static String name(WidgetRegistry registry) {
        return registry.get(GROUND_SPEED).style(BUILT_IN).name();
    }

    /** A copy of a built-in file whose name ends with the version. */
    private static byte[] widget(String id, int version) throws IOException {
        try (var file = WidgetLibraryTest.class.getResourceAsStream("/widgets/" + BUILT_IN + ".json")) {
            return new String(Objects.requireNonNull(file).readAllBytes(), UTF_8)
                    .replaceFirst("\"id\": *\"[^\"]*\"", "\"id\": \"" + id + "\"")
                    .replaceFirst("\"name\": *\"[^\"]*\"", "\"name\": \"Name " + version + "\"")
                    .replaceFirst("\"version\": *\\d+", "\"version\": " + version).getBytes(UTF_8);
        }
    }
}
