package com.nikipo.ardupilotoverlay.overlay.style.cards;

import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.LevelColors;
import com.nikipo.ardupilotoverlay.overlay.style.Limits;
import com.nikipo.ardupilotoverlay.overlay.style.NumberReading;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

/** Where a value lies between its limits and in which colour, for all cards with a bar, ring or fill. */
final class CardsScale {

    private final NumberReading reading;
    private final Limits limits;
    private final LevelColors levels;
    private final ColorProperty accent;
    private final ColorProperty track;

    CardsScale(Subject subject, CardsTheme theme) {
        boolean warns = subject.kind() == Subject.Kind.BATTERY || subject.kind() == Subject.Kind.SIGNAL;
        reading = subject.number();
        limits = new Limits(subject);
        levels = warns ? theme.levels() : null;
        accent = Drawing.accent(theme.accent());
        track = Drawing.track(theme.track());
    }

    List<StyleProperty<?>> properties() {
        List<StyleProperty<?>> all = new ArrayList<>(limits.properties());
        if (levels == null) {
            all.add(accent);
        } else {
            all.addAll(levels.properties());
        }
        all.add(track);
        return all;
    }

    boolean missing(StyleInput input) {
        return !Double.isFinite(reading.value(input));
    }

    /** The value as a fraction of the scale. */
    double end(StyleInput input) {
        return missing(input) ? start(input) : limits.fraction(input, reading.value(input));
    }

    /** Where bars begin: at zero, or at the end that is nearest to it. */
    double start(StyleInput input) {
        return limits.fraction(input, 0);
    }

    double valueAt(StyleInput input, double fraction) {
        return limits.valueAt(input, fraction);
    }

    /** The colour of the filled part. Without a value it is that of the empty part. */
    Color color(StyleInput input) {
        if (missing(input)) {
            return track(input);
        }
        return levels == null ? input.color(accent) : levels.of(input, end(input));
    }

    Color track(StyleInput input) {
        return input.color(track);
    }

    /** The texts at both ends, so that text sizes can be chosen for the longest value. */
    List<String> outerTexts(StyleInput input) {
        int decimals = input.get(reading.decimals()).intValue();
        return List.of(NumberReading.format(valueAt(input, 0), decimals),
                NumberReading.format(valueAt(input, 1), decimals));
    }
}
