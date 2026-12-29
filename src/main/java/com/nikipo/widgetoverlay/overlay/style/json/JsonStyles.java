package com.nikipo.widgetoverlay.overlay.style.json;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nikipo.widgetoverlay.overlay.style.Subject;
import com.nikipo.widgetoverlay.overlay.widget.WidgetStyle;
import com.nikipo.widgetoverlay.telemetry.TelemetryCapability;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The styles that come with the app: files in the resource folder "widgets", in the order of "gallery.json". Each
 * file is read only once.
 */
public final class JsonStyles {

    /**
     * @param kinds the ids of the styles for each kind of value, category after category. The first one of a category
     *              is used for new widgets
     * @param first another first style for single widgets
     */
    private record Gallery(Map<Subject.Kind, List<String>> kinds, Map<TelemetryCapability, String> first) {
    }

    private static final Gallery GALLERY = readGallery();
    private static final Map<String, Optional<StyleFile>> FILES = new ConcurrentHashMap<>();

    private JsonStyles() {
    }

    /** All styles for a widget, in the order of the gallery. */
    public static List<WidgetStyle> of(TelemetryCapability capability, Subject subject) {
        List<WidgetStyle> styles = new ArrayList<>();
        for (String id : GALLERY.kinds.get(subject.kind())) {
            styles.add(FILES.computeIfAbsent(id, JsonStyles::read).filter(file -> file.suits(subject))
                    .orElseThrow(() -> new IllegalStateException(id + " has no file for " + subject.kind()))
                    .style(subject));
        }
        String first = GALLERY.first.get(capability);
        styles.stream().filter(style -> style.id().equals(first)).findFirst().ifPresent(style -> {
            styles.remove(style);
            int start = 0;
            while (styles.get(start).category() != style.category()) {
                start++;
            }
            styles.add(start, style);
        });
        return styles;
    }

    /** The version of the file with this id, or 0 if there is none. */
    public static int version(String id) {
        return FILES.computeIfAbsent(id, JsonStyles::read).map(StyleFile::version).orElse(0);
    }

    private static Gallery readGallery() {
        try (InputStream content = JsonStyles.class.getResourceAsStream("/gallery.json")) {
            return new ObjectMapper().readValue(content, Gallery.class);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Optional<StyleFile> read(String id) {
        String name = id + ".json";
        try (InputStream content = JsonStyles.class.getResourceAsStream("/widgets/" + name)) {
            return content == null ? Optional.empty() : Optional.of(StyleFile.read(name, content.readAllBytes()));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
