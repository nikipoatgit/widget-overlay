package com.nikipo.ardupilotoverlay.ui.control;

import com.nikipo.ardupilotoverlay.settings.AppPreferences;
import javafx.stage.FileChooser;
import javafx.stage.Window;

import java.io.File;
import java.nio.file.Path;
import java.util.prefs.Preferences;

/** Asks the user for files. Each file type remembers its own last folder. */
public final class FileDialogs {

    public static final FileChooser.ExtensionFilter VIDEO =
            new FileChooser.ExtensionFilter(
                    "Video Files",
                    "*.mp4",
                    "*.mov",
                    "*.avi",
                    "*.mkv",
                    "*.webm",
                    "*.m4v",
                    "*.wmv",
                    "*.flv",
                    "*.mpg",
                    "*.mpeg",
                    "*.ts",
                    "*.mts",
                    "*.m2ts",
                    "*.3gp"
            );

    public static final FileChooser.ExtensionFilter TELEMETRY =
            new FileChooser.ExtensionFilter(
                    "Telemetry Files",
                    "*.bin", "*.tlog", "*.csv"
            );

    public static final FileChooser.ExtensionFilter PROJECT =
            new FileChooser.ExtensionFilter(
                    "Overlay Project",
                    "*.json"
            );

    private static final Preferences PREFERENCES = AppPreferences.node();

    private FileDialogs() {
    }

    /** Returns the chosen file, or null when the user cancels. */
    public static Path chooseFile(Window owner, String title, FileChooser.ExtensionFilter filter) {
        return remember(chooser(title, filter).showOpenDialog(owner), filter);
    }

    /** Returns the chosen location, or null when the user cancels. */
    public static Path chooseSaveFile(Window owner, String title, FileChooser.ExtensionFilter filter,
                                      String initialName) {
        FileChooser chooser = chooser(title, filter);
        chooser.setInitialFileName(initialName);
        return remember(chooser.showSaveDialog(owner), filter);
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
