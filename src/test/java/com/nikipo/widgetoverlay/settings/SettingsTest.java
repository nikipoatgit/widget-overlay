package com.nikipo.widgetoverlay.settings;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SettingsTest {

    /** Separate from the real settings of whoever runs the tests. */
    private final Preferences preferences = Preferences.userRoot().node("widget-overlay-test");

    @AfterEach
    void removeTestSettings() throws BackingStoreException {
        preferences.removeNode();
    }

    @Test
    void autosaveIsOnUntilTheUserTurnsItOff() {
        Settings settings = new Settings(preferences);
        assertTrue(settings.isAutosave());

        settings.autosaveProperty().set(false);

        assertFalse(new Settings(preferences).isAutosave(), "remembered for the next run");
    }

    @Test
    void looksForUpdatesUntilTheUserTurnsItOff() {
        Settings settings = new Settings(preferences);
        assertTrue(settings.isLookForUpdates());

        settings.lookForUpdatesProperty().set(false);

        assertFalse(new Settings(preferences).isLookForUpdates(), "remembered for the next run");
    }

    @Test
    void remembersTheAlignmentAids() {
        Settings settings = new Settings(preferences);
        assertTrue(settings.snapToEdgesProperty().get());
        assertFalse(settings.snapToGridProperty().get());

        settings.snapToEdgesProperty().set(false);
        settings.snapToGridProperty().set(true);

        Settings next = new Settings(preferences);
        assertFalse(next.snapToEdgesProperty().get());
        assertTrue(next.snapToGridProperty().get());
        assertTrue(next.snapToWidgetsProperty().get(), "not changed");
    }
}
