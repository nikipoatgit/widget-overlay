package com.nikipo.ardupilotoverlay.settings;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RecentProjectsTest {

    /** Separate from the real list of whoever runs the tests. */
    private final Preferences preferences = Preferences.userRoot().node("ardupilot-overlay-recent-test");
    private final RecentProjects recent = new RecentProjects(preferences);

    @AfterEach
    void removeTestSettings() throws BackingStoreException {
        preferences.removeNode();
    }

    private static Path project(String name) {
        return Path.of("projects", name + ".json").toAbsolutePath();
    }

    @Test
    void startsEmpty() {
        assertEquals(List.of(), recent.files());
    }

    @Test
    void keepsTheLastFourWithTheNewestFirst() {
        for (String name : List.of("a", "b", "c", "d", "e")) {
            recent.add(project(name));
        }
        assertEquals(List.of(project("e"), project("d"), project("c"), project("b")),
                new RecentProjects(preferences).files(), "remembered for the next run");
    }

    @Test
    void movesAProjectToTheTopInsteadOfListingItTwice() {
        recent.add(project("a"));
        recent.add(project("b"));
        recent.add(Path.of("projects", "..", "projects", "a.json"));
        assertEquals(List.of(project("a"), project("b")), recent.files());
    }
}
