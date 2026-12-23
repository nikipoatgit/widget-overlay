package com.nikipo.ardupilotoverlay.overlay.style.arc;

import com.nikipo.ardupilotoverlay.overlay.style.LevelColors;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;

import java.awt.Color;
import java.util.List;

/** The colour of a fill: the accent, or for batteries and signals a colour that warns when they get low. */
final class ArcColors {

    private final boolean warns;

    ArcColors(Subject subject) {
        warns = subject.kind() == Subject.Kind.BATTERY || subject.kind() == Subject.Kind.SIGNAL;
    }

    List<StyleProperty<?>> properties() {
        return warns ? LevelColors.DEFAULT.properties() : List.of(ArcDrawing.ACCENT);
    }

    Color of(StyleInput input, double fraction) {
        return warns ? LevelColors.DEFAULT.of(input, fraction) : input.color(ArcDrawing.ACCENT);
    }
}
