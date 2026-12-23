package com.nikipo.ardupilotoverlay.overlay.style.racing;

import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Limits;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

/** The settings and colours of a scale made of segments, with a limit zone at its end. */
final class RacingScale {

    static final ColorProperty LIMIT_COLOR =
            new ColorProperty("racing.limitColor", "Limit zone", "#ff4040ff", Section.COLORS);
    static final FlagProperty NUMBERS =
            new FlagProperty("racing.scaleNumbers", "Show scale numbers", true, Section.SCALE);

    private static final int MOST_DIVISIONS = 5;

    private final Limits limits;
    private final NumberProperty limitAt;
    private final NumberProperty divisions;

    RacingScale(Subject subject) {
        limits = new Limits(subject);
        // Only the user knows the limits of the aircraft, so the zone is turned off at first.
        limitAt = new NumberProperty("racing.limitAt", "Limit zone from (% of scale)",
                100.0, 0, 100, 5, Section.SCALE);
        double parts = Math.rint((subject.max() - subject.min()) / subject.step());
        divisions = new NumberProperty("racing.divisions", "Scale divisions",
                parts > MOST_DIVISIONS ? Math.ceil(parts / 2) : parts, 1, 20, 1, Section.SCALE);
    }

    List<StyleProperty<?>> properties() {
        List<StyleProperty<?>> all = new ArrayList<>(limits.properties());
        all.addAll(List.of(limitAt, LIMIT_COLOR, NUMBERS, divisions, RacingStyle.ACCENT, RacingStyle.TRACK));
        return all;
    }

    boolean applies(StyleProperty<?> property, StyleInput input) {
        return property == LIMIT_COLOR ? input.get(limitAt) < 100
                : property != divisions || input.get(NUMBERS);
    }

    Limits limits() {
        return limits;
    }

    /** The colour of one segment, which lights up gradually as the value passes it. */
    Color segment(StyleInput input, double value, int index, int count) {
        boolean limit = (index + 0.5) / count * 100 > input.get(limitAt);
        Color lit = input.color(limit ? LIMIT_COLOR : RacingStyle.ACCENT);
        Color unlit = limit ? Drawing.faded(lit, 0.5) : input.color(RacingStyle.TRACK);
        // Scales with negative values are filled from zero.
        double zero = limits.fraction(input, 0);
        double end = Double.isFinite(value) ? limits.fraction(input, value) : zero;
        double part = Math.min(index + 1, Math.max(zero, end) * count) - Math.max(index, Math.min(zero, end) * count);
        return Drawing.mix(unlit, lit, part);
    }

    /** From 0 to 1: how close a segment is to the end that is farthest from zero. */
    double distanceFromZero(StyleInput input, int index, int count) {
        double zero = limits.fraction(input, 0);
        return Math.abs((index + 0.5) / count - zero) / Math.max(zero, 1 - zero);
    }

    int divisions(StyleInput input) {
        return input.get(divisions).intValue();
    }

    /** The text of a mark on the scale. */
    String number(StyleInput input, int division) {
        return limits.numberAt(input, (double) division / divisions(input));
    }
}
