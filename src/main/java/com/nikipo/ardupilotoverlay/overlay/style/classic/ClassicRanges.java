package com.nikipo.ardupilotoverlay.overlay.style.classic;

import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.LevelColors;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;

/** Coloured arcs on the rim that show which part of the scale is normal and which needs care. */
final class ClassicRanges {

    private static final NumberProperty WIDTH =
            new NumberProperty("classic.rangeWidth", "Range width", 7.0, 2, 20, 1, Section.SCALE);
    private static final int PARTS = 100;

    private final FlagProperty shown;
    private final List<StyleProperty<?>> settings;
    private final BiFunction<StyleInput, Double, Color> colorAt;

    private ClassicRanges(boolean shown, List<StyleProperty<?>> settings,
                          BiFunction<StyleInput, Double, Color> colorAt) {
        this.shown = new FlagProperty("classic.ranges", "Coloured ranges", shown, Section.SCALE);
        this.settings = settings;
        this.colorAt = colorAt;
    }

    /** High values need care, as with speed. */
    static ClassicRanges high(ColorProperty normal, ColorProperty caution, ColorProperty limit) {
        NumberProperty cautionFrom =
                new NumberProperty("classic.caution", "Caution from (% of scale)", 70.0, 0, 100, 5, Section.SCALE);
        NumberProperty limitFrom =
                new NumberProperty("classic.limit", "Limit from (% of scale)", 90.0, 0, 100, 5, Section.SCALE);
        // Only the user knows the limits of the aircraft, so these ranges are turned off at first.
        return new ClassicRanges(false, List.of(normal, caution, limit, cautionFrom, limitFrom),
                (input, fraction) -> input.color(fraction * 100 >= input.get(limitFrom) ? limit
                        : fraction * 100 >= input.get(cautionFrom) ? caution : normal));
    }

    static ClassicRanges highOnDark() {
        return high(new ColorProperty("goodColor", "Normal range", ClassicInk.GREEN, Section.COLORS),
                new ColorProperty("warningColor", "Caution range", ClassicInk.AMBER, Section.COLORS),
                new ColorProperty("badColor", "Limit range", ClassicInk.CORAL, Section.COLORS));
    }

    /** Low values need care, as with a battery. */
    static ClassicRanges low() {
        LevelColors levels = new LevelColors(ClassicInk.GREEN, ClassicInk.AMBER, ClassicInk.CORAL);
        return new ClassicRanges(true, levels.properties(), levels::of);
    }

    List<StyleProperty<?>> properties() {
        List<StyleProperty<?>> all = new ArrayList<>(List.of(shown, WIDTH));
        all.addAll(settings);
        return all;
    }

    boolean applies(StyleProperty<?> property, StyleInput input) {
        return input.get(shown) || property != WIDTH && !settings.contains(property);
    }

    /** The room that the arcs take at the rim. */
    double width(StyleInput input) {
        return input.get(shown) ? input.get(WIDTH) : 0;
    }

    /** Draws the arcs just inside the radius. */
    void paint(Graphics2D g, StyleInput input, double radius, double start, double sweep) {
        if (!input.get(shown)) {
            return;
        }
        double width = input.get(WIDTH);
        int from = 0;
        for (int i = 1; i <= PARTS; i++) {
            Color color = color(input, from);
            if (i == PARTS || !color.equals(color(input, i))) {
                Drawing.arc(g, radius - width / 2, start + sweep * from / PARTS, sweep * (i - from) / PARTS,
                        width, BasicStroke.CAP_BUTT, color);
                from = i;
            }
        }
    }

    private Color color(StyleInput input, int part) {
        return colorAt.apply(input, (part + 0.5) / PARTS);
    }
}
