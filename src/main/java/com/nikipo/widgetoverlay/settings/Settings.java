package com.nikipo.widgetoverlay.settings;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;

import java.util.prefs.Preferences;

/**
 * The user's preferences for the whole app, remembered between runs. A settings
 * panel can bind its controls directly to these properties.
 */
public final class Settings {

    private static final Settings INSTANCE = new Settings(AppPreferences.node());

    private final BooleanProperty autosave;
    private final BooleanProperty lookForUpdates;
    private final BooleanProperty showGrid;
    private final BooleanProperty snapToGrid;
    private final BooleanProperty snapToEdges;
    private final BooleanProperty snapToWidgets;
    private final BooleanProperty snapToRightAngles;

    Settings(Preferences preferences) {
        autosave = remembered(preferences, "autosave", true);
        lookForUpdates = remembered(preferences, "lookForUpdates", true);
        showGrid = remembered(preferences, "showGrid", false);
        snapToGrid = remembered(preferences, "snapToGrid", false);
        snapToEdges = remembered(preferences, "snapToEdges", true);
        snapToWidgets = remembered(preferences, "snapToWidgets", true);
        snapToRightAngles = remembered(preferences, "snapToRightAngles", true);
    }

    private static BooleanProperty remembered(Preferences preferences, String key, boolean standard) {
        BooleanProperty property = new SimpleBooleanProperty(preferences.getBoolean(key, standard));
        property.addListener((observable, oldValue, value) -> preferences.putBoolean(key, value));
        return property;
    }

    public static Settings getInstance() {
        return INSTANCE;
    }

    public BooleanProperty autosaveProperty() { return autosave; }
    public boolean isAutosave() { return autosave.get(); }
    public BooleanProperty lookForUpdatesProperty() { return lookForUpdates; }
    public boolean isLookForUpdates() { return lookForUpdates.get(); }
    public BooleanProperty showGridProperty() { return showGrid; }
    public BooleanProperty snapToGridProperty() { return snapToGrid; }
    public BooleanProperty snapToEdgesProperty() { return snapToEdges; }
    public BooleanProperty snapToWidgetsProperty() { return snapToWidgets; }
    public BooleanProperty snapToRightAnglesProperty() { return snapToRightAngles; }
}
