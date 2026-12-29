package com.nikipo.widgetoverlay.overlay;

import com.nikipo.widgetoverlay.overlay.style.json.JsonStyles;
import com.nikipo.widgetoverlay.overlay.style.json.StyleFile;
import com.nikipo.widgetoverlay.overlay.widget.WidgetStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.stream.Stream;

/** The widget files that were downloaded, each saved as id.json in one folder. */
public final class WidgetLibrary implements WidgetStore {

    private static final Logger logger = LoggerFactory.getLogger(WidgetLibrary.class);
    /** Beside the log file, see logback.xml. */
    private static final WidgetLibrary INSTANCE = new WidgetLibrary(
            Path.of(System.getProperty("user.home"), ".widget-overlay", "widgets"));
    private static final String ENDING = ".json";
    /** Much longer than any widget needs. */
    private static final Duration CHECK_LIMIT = Duration.ofSeconds(10);

    private final Path folder;
    private final List<Runnable> listeners = new CopyOnWriteArrayList<>();
    private volatile Map<String, StyleFile> widgets = Map.of();

    public WidgetLibrary(Path folder) {
        this.folder = folder;
    }

    public static WidgetLibrary getInstance() {
        return INSTANCE;
    }

    /** By id. Empty until {@link #load} was called. */
    Map<String, StyleFile> widgets() {
        return widgets;
    }

    /** The listener is called on the thread that loads the widgets. */
    public void addListener(Runnable listener) {
        listeners.add(listener);
    }

    public void removeListener(Runnable listener) {
        listeners.remove(listener);
    }

    @Override
    public synchronized void load() {
        Map<String, StyleFile> found = new TreeMap<>();
        if (Files.isDirectory(folder)) {
            try (Stream<Path> files = Files.list(folder)) {
                for (Path file : files.filter(one -> one.toString().endsWith(ENDING)).toList()) {
                    read(file, found);
                }
            } catch (IOException e) {
                logger.warn("Cannot read the downloaded widgets: {}", e.toString());
            }
        }
        widgets = found;
        listeners.forEach(Runnable::run);
    }

    private static void read(Path file, Map<String, StyleFile> found) {
        String name = file.getFileName().toString();
        String id = name.substring(0, name.length() - ENDING.length());
        try {
            StyleFile widget = check(id, Files.readAllBytes(file));
            // An update of the app may bring a newer one.
            if (widget.version() > JsonStyles.version(id)) {
                found.put(id, widget);
            }
        } catch (IOException | IllegalArgumentException e) {
            logger.warn("Skipped a downloaded widget: {}", e.toString());
        }
    }

    @Override
    public boolean wants(String id, int version, int format) {
        StyleFile saved = widgets.get(id);
        return StyleFile.reads(format) && version > (saved == null
                ? JsonStyles.version(id) : saved.version());
    }

    @Override
    public synchronized void save(String id, int version, byte[] content) throws IOException {
        if (check(id, content).version() != version) {
            throw new IllegalArgumentException(id + ENDING + ": the version is not " + version);
        }
        Files.createDirectories(folder);
        Path temporary = Files.createTempFile(folder, id, ".tmp");
        try {
            Files.write(temporary, content);
            Files.move(temporary, folder.resolve(id + ENDING), StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    /** Reads the file and draws it once for every widget it suits, in a thread that may take too long. */
    private static StyleFile check(String id, byte[] content) {
        FutureTask<StyleFile> check = new FutureTask<>(() -> {
            StyleFile file = StyleFile.read(id + ENDING, content);
            WidgetRegistry.tryOut(file);
            return file;
        });
        Thread.ofPlatform().daemon().name("widget-check").start(check);
        try {
            return check.get(CHECK_LIMIT.toMillis(), TimeUnit.MILLISECONDS);
        } catch (ExecutionException e) {
            // Also errors, such as too little memory.
            throw new IllegalArgumentException(e.getCause() instanceof IllegalArgumentException mistake
                    ? mistake.getMessage() : id + ENDING + ": " + e.getCause(), e.getCause());
        } catch (TimeoutException e) {
            throw new IllegalArgumentException(id + ENDING + ": takes too long to draw", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalArgumentException(id + ENDING + ": the check was interrupted", e);
        }
    }
}
