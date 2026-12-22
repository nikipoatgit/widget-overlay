package com.nikipo.ardupilotoverlay.util;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;

import java.util.prefs.Preferences;

/**
 * The user's preferences for the whole app, remembered between runs. A settings
 * panel can bind its controls directly to these properties.
 */
public final class Settings {

    private static final Settings INSTANCE = new Settings(Preferences.userNodeForPackage(Settings.class));

    private final BooleanProperty autosave;

    Settings(Preferences preferences) {
        autosave = new SimpleBooleanProperty(preferences.getBoolean("autosave", true));
        autosave.addListener((observable, oldValue, value) -> preferences.putBoolean("autosave", value));
    }

    public static Settings getInstance() {
        return INSTANCE;
    }

    public BooleanProperty autosaveProperty() { return autosave; }
    public boolean isAutosave() { return autosave.get(); }
}
