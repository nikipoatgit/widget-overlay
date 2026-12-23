package com.nikipo.ardupilotoverlay.overlay.style;

import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;

import java.awt.Color;
import java.util.List;

/** The colours of states such as flight modes, for all styles that show them in colour. */
public final class StateColors {

    static final StateColors DEFAULT = new StateColors("#e2e8f0ff", "#38bdf8ff",
            Drawing.GOOD, Drawing.WARNING, Drawing.BAD);

    private final ColorProperty neutral;
    private final ColorProperty automatic;
    private final ColorProperty good;
    private final ColorProperty warning;
    private final ColorProperty bad;

    public StateColors(String neutral, String automatic, String good, String warning, String bad) {
        this.neutral = new ColorProperty("neutralColor", "Normal", neutral, Section.COLORS);
        this.automatic = new ColorProperty("automaticColor", "Automatic", automatic, Section.COLORS);
        this.good = new ColorProperty("goodColor", "Good", good, Section.COLORS);
        this.warning = new ColorProperty("warningColor", "Warning", warning, Section.COLORS);
        this.bad = new ColorProperty("badColor", "Bad", bad, Section.COLORS);
    }

    public List<StyleProperty<?>> properties() {
        return List.of(neutral, automatic, good, warning, bad);
    }

    public Color of(StyleInput input, StatusReading.Level level) {
        return input.color(switch (level) {
            case NEUTRAL -> neutral;
            case AUTOMATIC -> automatic;
            case GOOD -> good;
            case WARNING -> warning;
            case BAD -> bad;
        });
    }
}
