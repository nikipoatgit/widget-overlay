package com.nikipo.ardupilotoverlay.settings;

import java.util.prefs.Preferences;

/** Where the app remembers things between runs: the registry on Windows, files in the home folder elsewhere. */
public final class AppPreferences {

    /** Must not change, because users would lose their settings with an update. */
    private static final String PATH = "/com/nikipo/ardupilotoverlay/util";

    private AppPreferences() {
    }

    public static Preferences node() {
        return Preferences.userRoot().node(PATH);
    }
}
