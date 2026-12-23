package com.nikipo.ardupilotoverlay.overlay.style.launch;

import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.LevelColors;
import com.nikipo.ardupilotoverlay.overlay.style.Limits;
import com.nikipo.ardupilotoverlay.overlay.style.NumberReading;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

/** The part of a scale that is filled, and its colour. White, except when a battery or signal gets low. */
final class LaunchScale {

    private static final LevelColors LEVELS = new LevelColors(LaunchText.WHITE, Drawing.WARNING, Drawing.BAD);
    private static final ColorProperty FILL = Drawing.accent(LaunchText.WHITE);
    /** Space between the segments of a ring, in units. */
    private static final double SEGMENT_GAP = 5;

    private final Subject subject;
    private final NumberReading reading;
    private final Limits limits;
    private final boolean levels;

    LaunchScale(Subject subject) {
        this.subject = subject;
        this.reading = subject.number();
        this.limits = new Limits(subject);
        this.levels = subject.kind() == Subject.Kind.BATTERY || subject.kind() == Subject.Kind.SIGNAL;
    }

    List<StyleProperty<?>> properties() {
        List<StyleProperty<?>> all = new ArrayList<>(limits.properties());
        all.addAll(levels ? LEVELS.properties() : List.of(FILL));
        all.add(Drawing.TRACK);
        return all;
    }

    /** Whether the filled part starts at zero, somewhere on the scale, and not at the lower end. */
    boolean signed() {
        return subject.kind() == Subject.Kind.CLIMB;
    }

    /** Into how many equal parts the scale divides well. */
    int divisions() {
        double parts = (subject.max() - subject.min()) / subject.step();
        if (parts != Math.rint(parts)) {
            // Thirds give round numbers for the voltage of a battery.
            return 3;
        }
        return (int) (parts > 6 ? parts / 2 : parts);
    }

    boolean hasValue(StyleInput input) {
        return Double.isFinite(reading.value(input));
    }

    /** Where the filled part starts, from 0 to 1. */
    double start(StyleInput input) {
        return signed() ? limits.fraction(input, 0) : 0;
    }

    /** Where the value is, from 0 to 1. */
    double end(StyleInput input) {
        return hasValue(input) ? limits.fraction(input, reading.value(input)) : start(input);
    }

    Color color(StyleInput input) {
        return levels ? LEVELS.of(input, end(input)) : input.color(FILL);
    }

    /** The longest usual value. */
    String widest(StyleInput input) {
        String low = numberAt(input, 0, input.get(reading.decimals()).intValue());
        String high = numberAt(input, 1, input.get(reading.decimals()).intValue());
        return low.length() > high.length() ? low : high;
    }

    /** The number that belongs to a mark of the scale. */
    String numberAt(StyleInput input, double fraction) {
        double value = limits.valueAt(input, fraction);
        return numberAt(input, fraction, Math.abs(value - Math.rint(value)) < 0.01 ? 0 : 1);
    }

    private String numberAt(StyleInput input, double fraction, int decimals) {
        return NumberReading.format(limits.valueAt(input, fraction), decimals);
    }

    /**
     * Draws the scale as a ring around the origin.
     *
     * @param middle angle of the middle of the scale; 0 is up
     */
    void paintRing(Graphics2D g, StyleInput input, double radius, double width, double middle, double sweep,
                   int segments) {
        double low = Math.min(start(input), end(input));
        double high = Math.max(start(input), end(input));
        double gap = segments == 1 ? 0 : Math.toDegrees(SEGMENT_GAP / radius);
        double length = (sweep - gap * (segments - 1)) / segments;
        for (int i = 0; i < segments; i++) {
            double from = middle - sweep / 2 + i * (length + gap);
            Drawing.arc(g, radius, from, length, width, BasicStroke.CAP_BUTT, input.color(Drawing.TRACK));
            double filledFrom = Math.max(0, low * segments - i);
            double filledTo = Math.min(1, high * segments - i);
            if (filledTo > filledFrom) {
                Drawing.arc(g, radius, from + filledFrom * length, (filledTo - filledFrom) * length, width,
                        BasicStroke.CAP_BUTT, color(input));
            }
        }
        if (signed()) {
            Drawing.tick(g, middle + sweep * (start(input) - 0.5), radius - width / 2 - 5, radius + width / 2, 3,
                    color(input));
        }
    }
}
