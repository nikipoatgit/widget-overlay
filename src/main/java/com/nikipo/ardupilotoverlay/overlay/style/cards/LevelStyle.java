package com.nikipo.ardupilotoverlay.overlay.style.cards;

import com.nikipo.ardupilotoverlay.overlay.style.BaseStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.LevelColors;
import com.nikipo.ardupilotoverlay.overlay.style.Limits;
import com.nikipo.ardupilotoverlay.overlay.style.NumberReading;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

/** A low card with a battery or signal symbol that fills with the value and changes colour when it gets low. */
final class LevelStyle extends BaseStyle {

    private static final FlagProperty SHOW_VALUE = new FlagProperty("level.value", "Show value", true, Section.CONTENT);

    private static final double HEIGHT = 56;
    private static final double BATTERY_WIDTH = 104;
    private static final double SIGNAL_WIDTH = 74;
    private static final int SIGNAL_BARS = 5;
    private static final double GAP = 18;
    private static final double UNIT_GAP = 6;
    private static final Lettering NUMBER = Lettering.of(CardsTheme.FONT, 52);
    private static final Lettering UNIT = Lettering.of(CardsTheme.FONT, 27);

    private final NumberReading reading;
    private final boolean battery;
    private final Limits limits;

    LevelStyle(StyleCategory category, Subject subject) {
        super(category, "level", subject.kind() == Subject.Kind.BATTERY ? "Battery" : "Signal bars",
                CardsTheme.DARK.tile());
        this.reading = subject.number();
        this.battery = subject.kind() == Subject.Kind.BATTERY;
        this.limits = new Limits(subject);
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        // There is no room for a label; the symbol replaces it.
        List<StyleProperty<?>> all = new ArrayList<>(reading.properties());
        all.remove(reading.label());
        all.addAll(limits.properties());
        all.addAll(LevelColors.DEFAULT.properties());
        all.addAll(List.of(SHOW_VALUE, Drawing.TEXT, Drawing.TRACK));
        return all;
    }

    @Override
    protected Size contentSize(StyleInput input) {
        double width = battery ? BATTERY_WIDTH : SIGNAL_WIDTH;
        if (input.get(SHOW_VALUE)) {
            width += GAP + valueWidth(input);
        }
        return new Size(width, HEIGHT);
    }

    /** Wide enough for all values up to the limits and for the unit, so the card keeps its size. */
    private double valueWidth(StyleInput input) {
        int decimals = input.get(reading.decimals()).intValue();
        double widest = NUMBER.width(reading.text(input));
        for (double end : new double[]{0, 1}) {
            widest = Math.max(widest, NUMBER.width(NumberReading.format(limits.valueAt(input, end), decimals)));
        }
        String unit = input.units().unitFor(input.get(reading.unit())).strip();
        return unit.isEmpty() ? widest : widest + UNIT_GAP + UNIT.width(unit);
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        double level = limits.fraction(input, reading.value(input));
        Color color = LevelColors.DEFAULT.of(input, level);
        double textX;
        if (battery) {
            paintBattery(g, input, level, color);
            textX = BATTERY_WIDTH + GAP;
        } else {
            paintSignal(g, input, level, color);
            textX = SIGNAL_WIDTH + GAP;
        }
        if (input.get(SHOW_VALUE)) {
            double baseline = (HEIGHT + NUMBER.capitalHeight()) / 2;
            NUMBER.drawWithUnit(g, reading.text(input), textX, baseline, input.color(Drawing.TEXT),
                    UNIT, reading.unit(input), UNIT_GAP, input.color(Drawing.TEXT));
        }
    }

    private static void paintBattery(Graphics2D g, StyleInput input, double level, Color color) {
        double body = BATTERY_WIDTH - 10;
        Color outline = input.color(Drawing.TEXT);
        Drawing.line(g, new RoundRectangle2D.Double(2, 4, body - 4, HEIGHT - 8, 20, 20), outline, 4);
        g.fill(new RoundRectangle2D.Double(body + 3, HEIGHT / 2 - 9, 6, 18, 5, 5));
        double full = body - 18;
        g.setColor(input.color(Drawing.TRACK));
        g.fill(new RoundRectangle2D.Double(9, 11, full, HEIGHT - 22, 10, 10));
        if (level > 0) {
            g.setColor(color);
            g.fill(new RoundRectangle2D.Double(9, 11, Math.max(8, full * level), HEIGHT - 22, 10, 10));
        }
    }

    private static void paintSignal(Graphics2D g, StyleInput input, double level, Color color) {
        double step = SIGNAL_WIDTH / SIGNAL_BARS;
        for (int i = 0; i < SIGNAL_BARS; i++) {
            double height = HEIGHT * (0.28 + 0.72 * i / (SIGNAL_BARS - 1));
            g.setColor(level * SIGNAL_BARS > i ? color : input.color(Drawing.TRACK));
            g.fill(new RoundRectangle2D.Double(i * step, HEIGHT - height, step - 5, height, 6, 6));
        }
    }
}
