package com.nikipo.widgetoverlay.ui.control;

import com.nikipo.widgetoverlay.settings.AppPreferences;
import javafx.stage.FileChooser;
import javafx.stage.Window;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.prefs.Preferences;
import java.util.stream.Stream;

/** Asks the user for files. Each file type remembers its own last folder. */
public final class FileDialogs {

    public static final FileChooser.ExtensionFilter VIDEO = filter("Video Files",
            "mp4", "mov", "avi", "mkv", "webm", "m4v", "wmv", "flv", "mpg", "mpeg", "ts", "mts", "m2ts", "3gp");

    public static final FileChooser.ExtensionFilter TELEMETRY = filter("Telemetry Files", "bin", "tlog", "csv");

    public static final FileChooser.ExtensionFilter PROJECT = filter("Overlay Project", "json");

    private static final Preferences PREFERENCES = AppPreferences.node();

    private FileDialogs() {
    }

    /** Returns the chosen file, or null when the user cancels. */
    public static Path chooseFile(Window owner, String title, FileChooser.ExtensionFilter filter) {
        return remember(chooser(title, filter).showOpenDialog(owner), filter);
    }

    /** Returns the chosen location with the extension of the filter, or null if cancelled or the name is taken. */
    public static Path chooseSaveFile(Window owner, String title, FileChooser.ExtensionFilter filter,
                                      String initialName) {
        FileChooser chooser = chooser(title, filter);
        chooser.setInitialFileName(initialName);
        Path file = remember(chooser.showSaveDialog(owner), filter);
        String extension = filter.getExtensions().getFirst().substring(1);
        if (file == null || file.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(extension)) {
            return file;
        }
        file = file.resolveSibling(file.getFileName() + extension);
        // The system only asked about the name without the extension.
        if (Files.exists(file)) {
            Dialogs.showError("File already exists", "Choose another name than " + file.getFileName() + ".");
            return null;
        }
        return file;
    }

    /** Linux tells upper and lower case apart, and cameras write names such as DJI_0001.MP4. */
    private static FileChooser.ExtensionFilter filter(String description, String... extensions) {
        return new FileChooser.ExtensionFilter(description, Stream.of(extensions)
                .flatMap(extension -> Stream.of("*." + extension, "*." + extension.toUpperCase(Locale.ROOT)))
                .toList());
    }

    private static FileChooser chooser(String title, FileChooser.ExtensionFilter filter) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(title);
        chooser.getExtensionFilters().add(filter);
        File directory = new File(PREFERENCES.get(directoryKey(filter), ""));
        if (directory.isDirectory()) {
            chooser.setInitialDirectory(directory);
        }
        return chooser;
    }

    private static Path remember(File file, FileChooser.ExtensionFilter filter) {
        if (file == null) {
            return null;
        }
        PREFERENCES.put(directoryKey(filter), file.getAbsoluteFile().getParent());
        return file.toPath().toAbsolutePath();
    }

    private static String directoryKey(FileChooser.ExtensionFilter filter) {
        return "lastDirectory." + filter.getDescription();
    }
}
