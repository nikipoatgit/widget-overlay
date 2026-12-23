package com.nikipo.ardupilotoverlay.overlay.style.minimal;

import com.nikipo.ardupilotoverlay.overlay.style.LevelColors;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;

import java.awt.Color;
import java.util.List;

/** Colour of the filled part of a scale: the accent, or for batteries and signals white until they get low. */
final class MinimalFill {

    private static final LevelColors LEVELS =
            new LevelColors("#ffffffff", MinimalDrawing.WARNING, MinimalDrawing.BAD);

    private final boolean level;

    MinimalFill(Subject subject) {
        level = subject.kind() == Subject.Kind.BATTERY || subject.kind() == Subject.Kind.SIGNAL;
    }

    List<StyleProperty<?>> properties() {
        return level ? LEVELS.properties() : List.of(MinimalDrawing.ACCENT);
    }

    /** @param fraction from 0 (empty) to 1 (full) */
    Color of(StyleInput input, double fraction) {
        return level ? LEVELS.of(input, fraction) : input.color(MinimalDrawing.ACCENT);
    }
}
