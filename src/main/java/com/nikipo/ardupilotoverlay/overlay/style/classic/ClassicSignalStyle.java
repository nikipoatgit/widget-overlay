package com.nikipo.ardupilotoverlay.overlay.style.classic;

import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.LevelColors;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

/** A ring of ticks that grow like a volume dial. The ticks up to the value light up. */
final class ClassicSignalStyle extends ClassicGaugeStyle {

    private static final String ID = "classicSignal";
    private static final LevelColors LEVELS =
            new LevelColors(ClassicInk.GREEN, ClassicInk.AMBER, ClassicInk.CORAL);
    private static final ColorProperty TRACK = Drawing.track("#f5f2eb52");
    private static final NumberProperty TICKS =
            new NumberProperty(key(ID, "ticks"), "Number of ticks", 21.0, 5, 41, 2, Section.SCALE);
    private static final NumberProperty TICK_WIDTH =
            new NumberProperty(key(ID, "tickWidth"), "Tick width", 5.0, 2, 14, 1, Section.SCALE);

    private static final double RADIUS = 96;
    private static final double START = -130;
    private static final double SWEEP = 260;
    private static final double SHORTEST = 6;
    private static final double LONGEST = 26;

    ClassicSignalStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Signal dial", subject, ClassicInk.DARK, 46, PanelLook.disc(ClassicInk.FACE, 8));
    }

    @Override
    List<StyleProperty<?>> dialProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(limits.properties());
        all.addAll(LEVELS.properties());
        all.addAll(List.of(TRACK, TICKS, TICK_WIDTH));
        return all;
    }

    @Override
    boolean dialApplies(StyleProperty<?> property, StyleInput input) {
        return true;
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(2 * RADIUS, 2 * RADIUS);
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        g.translate(RADIUS, RADIUS);
        double level = limits.fraction(input, reading.value(input));
        int last = input.get(TICKS).intValue() - 1;
        for (int i = 0; i <= last; i++) {
            double part = (double) i / last;
            boolean lit = level > 0 && part <= level + 0.001;
            Drawing.tick(g, START + SWEEP * part, RADIUS, RADIUS - SHORTEST - (LONGEST - SHORTEST) * part,
                    input.get(TICK_WIDTH), lit ? LEVELS.of(input, level) : input.color(TRACK));
        }
        paintValue(g, input, 0, 0, 0, 90);
        paintLabel(g, input, 0, 72, 0, 90);
        paintNeedleTip(g, input, START, SWEEP, 50, RADIUS - LONGEST - 3);
    }
}
