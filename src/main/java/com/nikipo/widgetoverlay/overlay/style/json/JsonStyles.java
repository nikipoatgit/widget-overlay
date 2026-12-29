package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.style.Subject;
import com.nikipo.widgetoverlay.overlay.widget.WidgetStyle;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** The styles that are described by files in the resource folder "widgets". Each file is read only once. */
public final class JsonStyles {

    private static final Map<String, Optional<StyleFile>> FILES = new ConcurrentHashMap<>();

    private JsonStyles() {
    }

    /** The style from the file with this id, or nothing if there is no file for the id and this kind of value. */
    public static Optional<WidgetStyle> find(String id, Subject subject) {
        return FILES.computeIfAbsent(id, JsonStyles::read).filter(file -> file.suits(subject))
                .map(file -> file.style(subject));
    }

    /** The version of the file with this id, or 0 if there is none. */
    public static int version(String id) {
        return FILES.computeIfAbsent(id, JsonStyles::read).map(StyleFile::version).orElse(0);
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
