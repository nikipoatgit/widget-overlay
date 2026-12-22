package com.nikipo.ardupilotoverlay.util;

import javafx.stage.FileChooser;
import javafx.stage.Window;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.prefs.Preferences;

public final class FileUtility {

    private static final Preferences PREFERENCES = Preferences.userNodeForPackage(FileUtility.class);

    private FileUtility() {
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

    public static void requireReadableFile(Path file) throws IOException {
        if (!Files.isRegularFile(file)) {
            throw new IOException("File not found: " + file);
        }
        if (!Files.isReadable(file)) {
            throw new IOException("File cannot be read: " + file);
        }
        if (Files.size(file) == 0) {
            throw new IOException("File is empty: " + file);
        }
    }

    public static String getFileNameWithoutExtension(Path path) {
        String name = path.getFileName().toString();
        int dot = name.lastIndexOf('.');
        return dot > 0 ? name.substring(0, dot) : name;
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

    /** Each file type remembers its own last folder. */
    private static String directoryKey(FileChooser.ExtensionFilter filter) {
        return "lastDirectory." + filter.getDescription();
    }
}
