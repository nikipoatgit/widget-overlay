package com.nikipo.ardupilotoverlay.overlay.style.broadcast;

import com.nikipo.ardupilotoverlay.overlay.style.LevelColors;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;

import java.awt.Color;
import java.util.List;

/** The colour of the filled part of a scale: a warning colour for batteries and signals, one colour for the rest. */
final class BroadcastFill {

    private static final ColorProperty COLOR =
            new ColorProperty("broadcast.fill", "Filled part", Broadcast.LIGHT_BLUE, Section.COLORS);

    private final boolean levels;

    BroadcastFill(Subject subject) {
        levels = subject.kind() == Subject.Kind.BATTERY || subject.kind() == Subject.Kind.SIGNAL;
    }

    List<StyleProperty<?>> properties() {
        return levels ? LevelColors.DEFAULT.properties() : List.of(COLOR);
    }

    boolean owns(StyleProperty<?> property) {
        return properties().contains(property);
    }

    Color color(StyleInput input, double fraction) {
        return levels ? LevelColors.DEFAULT.of(input, fraction) : input.color(COLOR);
    }
}
