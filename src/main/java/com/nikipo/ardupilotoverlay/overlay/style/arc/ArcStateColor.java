package com.nikipo.ardupilotoverlay.overlay.style.arc;

import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Reading;
import com.nikipo.ardupilotoverlay.overlay.style.StateColors;
import com.nikipo.ardupilotoverlay.overlay.style.StatusReading;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;

import java.awt.Color;
import java.util.List;

/** The colour of an arc without a scale: the colour of a state, or the accent for everything else. */
record ArcStateColor(Reading reading) {

    private static final StateColors STATES =
            new StateColors("#ffffffff", "#22d3eeff", Drawing.GOOD, Drawing.WARNING, Drawing.BAD);

    List<StyleProperty<?>> properties() {
        return reading instanceof StatusReading ? STATES.properties() : List.of(ArcDrawing.ACCENT);
    }

    /** Dimmed while there is no value. */
    Color of(StyleInput input) {
        Color color = reading instanceof StatusReading status ? STATES.of(input, status.level(input))
                : input.color(ArcDrawing.ACCENT);
        return reading.text(input).startsWith(Reading.MISSING) ? Drawing.faded(color, 0.4) : color;
    }
}
