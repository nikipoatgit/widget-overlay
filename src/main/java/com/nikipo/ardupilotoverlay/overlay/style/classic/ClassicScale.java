package com.nikipo.ardupilotoverlay.overlay.style.classic;

import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.Limits;
import com.nikipo.ardupilotoverlay.overlay.style.NumberReading;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

/** Printed ticks and numbers of a dial, with coloured ranges on the rim. */
final class ClassicScale {

    private static final NumberProperty SMALL_TICKS =
            new NumberProperty("classic.smallTicks", "Parts between numbers", 5.0, 1, 10, 1, Section.SCALE);
    private static final NumberProperty TICK_WIDTH =
            new NumberProperty("classic.tickWidth", "Tick width", 3.0, 1, 10, 1, Section.SCALE);
    private static final FlagProperty NUMBERS =
            new FlagProperty("classic.numbers", "Scale numbers", true, Section.SCALE);
    private static final NumberProperty NUMBER_SIZE =
            new NumberProperty("classic.numberSize", "Scale number size", 21.0, 12, 40, 1, Section.TEXT);

    private static final double LONG_TICK = 15;
    private static final double SHORT_TICK = 8;
    private static final double GAP = 4;
    /** More numbers than this would run into each other. */
    private static final int MOST_NUMBERS = 13;

    private final Limits limits;
    private final ClassicRanges ranges;
    private final ColorProperty color;
    private final NumberProperty step;
    private final boolean signed;

    /** @param ranges null for a scale without coloured ranges */
    ClassicScale(Subject subject, Limits limits, ClassicRanges ranges, ColorProperty color) {
        this.limits = limits;
        this.ranges = ranges;
        this.color = color;
        this.signed = subject.kind() != Subject.Kind.CLIMB;
        // At most eight steps, so the numbers have room.
        double wanted = (subject.max() - subject.min()) / subject.step() > 8 ? 2 * subject.step() : subject.step();
        this.step = new NumberProperty("classic.step", "Number every", wanted, 0.1, 10_000, 1, Section.SCALE,
                subject.number().usualUnit());
    }

    List<StyleProperty<?>> properties() {
        List<StyleProperty<?>> all = new ArrayList<>(List.of(color));
        all.addAll(limits.properties());
        all.addAll(List.of(step, SMALL_TICKS, TICK_WIDTH, NUMBERS, NUMBER_SIZE));
        if (ranges != null) {
            all.addAll(ranges.properties());
        }
        return all;
    }

    boolean applies(StyleProperty<?> property, StyleInput input) {
        return property == NUMBER_SIZE ? input.get(NUMBERS) : ranges == null || ranges.applies(property, input);
    }

    /** Draws everything inside a radius around the origin. Angles are like on a compass. */
    void paint(Graphics2D g, StyleInput input, double radius, double start, double sweep) {
        double outer = radius;
        if (ranges != null) {
            ranges.paint(g, input, radius, start, sweep);
            double width = ranges.width(input);
            outer = width > 0 ? radius - width - GAP : radius;
        }
        double low = Math.min(limits.valueAt(input, 0), limits.valueAt(input, 1));
        double high = Math.max(limits.valueAt(input, 0), limits.valueAt(input, 1));
        double major = input.get(step);
        while ((high - low) / major > MOST_NUMBERS) {
            major *= 2;
        }
        int parts = input.get(SMALL_TICKS).intValue();
        double minor = major / parts;
        double tickWidth = input.get(TICK_WIDTH);
        Color ink = input.color(color);
        for (long i = (long) Math.ceil(low / minor - 0.001); i * minor <= high + minor * 0.001; i++) {
            double value = i * minor;
            double angle = start + sweep * limits.fraction(input, value);
            boolean numbered = i % parts == 0;
            Drawing.tick(g, angle, outer, outer - (numbered ? LONG_TICK : SHORT_TICK),
                    numbered ? tickWidth : tickWidth * 0.7, numbered ? ink : Drawing.faded(ink, 0.7));
            if (numbered && input.get(NUMBERS)) {
                paintNumber(g, input, format(value, major), angle, outer - LONG_TICK - GAP, ink);
            }
        }
    }

    /** Puts the number as close to the tick as its shape allows. */
    private static void paintNumber(Graphics2D g, StyleInput input, String text, double angle, double radius,
                                    Color color) {
        Lettering font = Lettering.of(input.get(ClassicParts.FONT), input.get(NUMBER_SIZE));
        double x = Math.sin(Math.toRadians(angle));
        double y = -Math.cos(Math.toRadians(angle));
        double distance = radius - Math.abs(x) * font.width(text) / 2 - Math.abs(y) * font.capitalHeight() / 2;
        font.drawCentered(g, text, x * distance, y * distance, color);
    }

    private String format(double value, double major) {
        // On a climb dial the side already tells up from down.
        return NumberReading.format(signed ? value : Math.abs(value), major == Math.rint(major) ? 0 : 1);
    }
}
