package com.nikipo.ardupilotoverlay.overlay.style.cockpit;

import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;

import java.awt.Color;
import java.util.List;

/** Coloured ranges of an engine scale: good, low and very low for batteries and signals, one colour for the rest. */
final class CockpitBands {

    /** Fine enough, because the limits are whole percentages. */
    private static final int STEPS = 100;

    interface Painter {
        /** @param from start of the band as a fraction of the scale */
        void paint(double from, double to, Color color);
    }

    private final boolean levels;

    CockpitBands(Subject subject) {
        levels = subject.kind() == Subject.Kind.BATTERY || subject.kind() == Subject.Kind.SIGNAL;
    }

    List<StyleProperty<?>> properties() {
        return levels ? CockpitStyle.LEVELS.properties() : List.of(CockpitStyle.ACCENT);
    }

    /** Whether there are several ranges, which are worth showing on the scale. */
    boolean several() {
        return levels;
    }

    Color color(StyleInput input, double fraction) {
        return levels ? CockpitStyle.LEVELS.of(input, fraction) : input.color(CockpitStyle.ACCENT);
    }

    /** Neighbouring parts of one colour are painted as one band. */
    void forEach(StyleInput input, Painter painter) {
        int start = 0;
        for (int i = 1; i <= STEPS; i++) {
            Color color = color(input, (double) start / STEPS);
            if (i == STEPS || !color.equals(color(input, (double) i / STEPS))) {
                painter.paint((double) start / STEPS, (double) i / STEPS, color);
                start = i;
            }
        }
    }
}
