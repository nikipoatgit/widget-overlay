package com.nikipo.ardupilotoverlay.overlay.style;

import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Color;
import java.util.List;

/** Colours that warn when a battery or signal gets low, with limits the user can change. */
public final class LevelColors {

    public static final LevelColors DEFAULT = new LevelColors(Drawing.GOOD, Drawing.WARNING, Drawing.BAD);

    private static final NumberProperty WARNING_AT =
            new NumberProperty("warningAt", "Low below (% full)", 40.0, 0, 100, 5, Section.SCALE);
    private static final NumberProperty BAD_AT =
            new NumberProperty("badAt", "Very low below (% full)", 20.0, 0, 100, 5, Section.SCALE);

    private final ColorProperty good;
    private final ColorProperty warning;
    private final ColorProperty bad;

    public LevelColors(String good, String warning, String bad) {
        this.good = new ColorProperty("goodColor", "Good", good, Section.COLORS);
        this.warning = new ColorProperty("warningColor", "Low", warning, Section.COLORS);
        this.bad = new ColorProperty("badColor", "Very low", bad, Section.COLORS);
    }

    public List<StyleProperty<?>> properties() {
        return List.of(good, warning, bad, WARNING_AT, BAD_AT);
    }

    /** @param fraction from 0 (empty) to 1 (full) */
    public Color of(StyleInput input, double fraction) {
        return input.color(fraction * 100 < input.get(BAD_AT) ? bad
                : fraction * 100 < input.get(WARNING_AT) ? warning : good);
    }
}
