package com.nikipo.ardupilotoverlay.settings;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.prefs.Preferences;

/** The project files used last, the newest first. Remembered between runs. */
public final class RecentProjects {

    private static final int LIMIT = 4;
    private static final RecentProjects INSTANCE = new RecentProjects(AppPreferences.node());

    private final Preferences preferences;

    RecentProjects(Preferences preferences) {
        this.preferences = preferences;
    }

    public static RecentProjects getInstance() {
        return INSTANCE;
    }

    /** Files may have been moved or deleted meanwhile. */
    public List<Path> files() {
        List<Path> files = new ArrayList<>();
        for (int i = 0; i < LIMIT; i++) {
            String file = preferences.get(key(i), null);
            if (file != null) {
                files.add(Path.of(file));
            }
        }
        return files;
    }

    /** Puts a project first. The oldest one is forgotten if there are too many. */
    public void add(Path file) {
        Path newest = file.toAbsolutePath().normalize();
        List<Path> files = files();
        files.remove(newest);
        files.addFirst(newest);
        for (int i = 0; i < Math.min(files.size(), LIMIT); i++) {
            preferences.put(key(i), files.get(i).toString());
        }
    }

    private static String key(int index) {
        return "recentProject." + index;
    }
}
