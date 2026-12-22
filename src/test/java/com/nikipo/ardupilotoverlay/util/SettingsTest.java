package com.nikipo.ardupilotoverlay.util;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SettingsTest {

    /** Separate from the real settings of whoever runs the tests. */
    private final Preferences preferences = Preferences.userRoot().node("ardupilot-overlay-test");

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
}
