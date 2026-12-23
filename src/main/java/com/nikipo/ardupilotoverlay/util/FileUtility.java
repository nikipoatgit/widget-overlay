package com.nikipo.ardupilotoverlay.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class FileUtility {

    private FileUtility() {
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
}
