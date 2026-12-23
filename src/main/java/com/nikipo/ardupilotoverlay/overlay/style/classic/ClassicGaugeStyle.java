package com.nikipo.ardupilotoverlay.overlay.style.classic;

import com.nikipo.ardupilotoverlay.overlay.style.BaseStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.Limits;
import com.nikipo.ardupilotoverlay.overlay.style.NumberReading;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

/** What all instruments for a single number have in common: a needle, a number window, a unit and a label. */
abstract class ClassicGaugeStyle extends BaseStyle {

    private static final FlagProperty SHOW_VALUE =
            new FlagProperty("classic.showValue", "Show number", true, Section.CONTENT);
    private static final NumberProperty NEEDLE_WIDTH =
            new NumberProperty("classic.needleWidth", "Needle width", 9.0, 3, 24, 1, Section.DETAILS);
    /** Compared to the number. */
    private static final double UNIT_SIZE = 0.6;
    private static final double UNIT_GAP = 5;

    final NumberReading reading;
    final Limits limits;
    final ClassicInk ink;
    private final NumberProperty valueSize;
    /** Climb instruments print the unit on their face instead. */
    private final boolean unitInWindow;

    ClassicGaugeStyle(StyleCategory category, String id, String name, Subject subject, ClassicInk ink,
                      double valueSize, PanelLook look) {
        super(category, id, name, look);
        this.reading = subject.number();
        this.limits = new Limits(subject);
        this.ink = ink;
        this.valueSize = new NumberProperty(key(id, "valueSize"), "Number size", valueSize, 16, 80, 2, Section.TEXT);
        this.unitInWindow = subject.kind() != Subject.Kind.CLIMB;
    }

    /** The settings of scale and colours that only some instruments have. */
    abstract List<StyleProperty<?>> dialProperties();

    abstract boolean dialApplies(StyleProperty<?> property, StyleInput input);

    @Override
    protected final List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(reading.properties());
        all.addAll(List.of(SHOW_VALUE, ClassicParts.SHOW_LABEL, ink.text(), ink.label(), ink.needle(), ink.window()));
        all.addAll(dialProperties());
        all.addAll(List.of(ClassicParts.FONT, valueSize, ClassicParts.LABEL_SIZE, NEEDLE_WIDTH));
        return all;
    }

    @Override
    protected final boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        if (property == reading.label() || property == ink.label() && unitInWindow
                || property == ClassicParts.LABEL_SIZE && unitInWindow) {
            return input.get(ClassicParts.SHOW_LABEL);
        }
        if (property == ink.text() || property == ink.window() || property == valueSize
                || property == reading.decimals() || property == reading.unit() && unitInWindow) {
            return input.get(SHOW_VALUE);
        }
        return dialApplies(property, input);
    }

    /** Draws a needle that turns on the origin. There is none without a value. */
    void paintNeedle(Graphics2D g, StyleInput input, double start, double sweep, double length) {
        double width = input.get(NEEDLE_WIDTH);
        Color color = input.color(ink.needle());
        if (hasValue(input)) {
            ClassicParts.needle(g, angle(input, start, sweep), -1.6 * width, length, width, color);
        }
        ClassicParts.hub(g, 3 + width * 0.8, hasValue(input) ? color : Drawing.faded(color, 0.4));
    }

    /** Draws only the outer part of a needle, which leaves the middle free for text. */
    void paintNeedleTip(Graphics2D g, StyleInput input, double start, double sweep, double from, double to) {
        if (hasValue(input)) {
            ClassicParts.needle(g, angle(input, start, sweep), from, to, input.get(NEEDLE_WIDTH),
                    input.color(ink.needle()));
        }
    }

    boolean hasValue(StyleInput input) {
        return Double.isFinite(reading.value(input));
    }

    double angle(StyleInput input, double start, double sweep) {
        return start + sweep * limits.fraction(input, reading.value(input));
    }

    /**
     * Draws the number in its window, which is as wide as the longest value of the scale needs.
     *
     * @param side where x lies: -1 at the left edge of the window, 0 in its middle, 1 at its right edge
     */
    void paintValue(Graphics2D g, StyleInput input, double x, double y, int side, double maxWidth) {
        if (!input.get(SHOW_VALUE)) {
            return;
        }
        String text = reading.text(input);
        String unit = unitInWindow ? reading.unit(input) : "";
        // Measured even while there is no value, so the window keeps its size.
        String unitSpace = unitInWindow ? input.units().unitFor(input.get(reading.unit())).strip() : "";
        double size = input.get(valueSize);
        double width = contentWidth(input, size, text, unitSpace);
        double padding = size * 0.22;
        double shrink = Math.min(1, (maxWidth - 2 * padding) / width);
        width *= shrink;
        Lettering font = Lettering.of(input.get(ClassicParts.FONT), size * shrink);
        Lettering unitFont = Lettering.of(input.get(ClassicParts.FONT), size * shrink * UNIT_SIZE);

        double middle = x - side * (width / 2 + padding);
        ClassicParts.window(g, middle, y, width + 2 * padding, font.capitalHeight() + 2 * padding * 0.85,
                input.color(ink.window()));
        double gap = UNIT_GAP * shrink;
        double textWidth = font.width(text) + (unit.isEmpty() ? 0 : gap + unitFont.width(unit));
        double baseline = y + font.capitalHeight() / 2;
        font.drawWithUnit(g, text, middle - textWidth / 2, baseline, input.color(ink.text()),
                unitFont, unit, gap, input.color(ink.text()));
    }

    /** Room for the value, and for both ends of the scale. */
    private double contentWidth(StyleInput input, double size, String text, String unit) {
        Lettering font = Lettering.of(input.get(ClassicParts.FONT), size);
        int decimals = input.get(reading.decimals()).intValue();
        double widest = font.width(text);
        for (double end : new double[]{0, 1}) {
            widest = Math.max(widest, font.width(NumberReading.format(limits.valueAt(input, end), decimals)));
        }
        return unit.isEmpty() ? widest
                : widest + UNIT_GAP + Lettering.of(input.get(ClassicParts.FONT), size * UNIT_SIZE).width(unit);
    }

    void paintUnit(Graphics2D g, StyleInput input, double x, double y, double maxWidth) {
        ClassicParts.caption(g, input, reading.unit(input), x, y, maxWidth, input.color(ink.label()));
    }

    /** Draws the label in one line, with x at its left edge (-1), its middle (0) or its right edge (1). */
    void paintLabel(Graphics2D g, StyleInput input, double x, double y, int side, double maxWidth) {
        if (input.get(ClassicParts.SHOW_LABEL)) {
            String text = input.get(reading.label());
            double width = ClassicParts.captionFont(input, text, maxWidth).width(text);
            ClassicParts.caption(g, input, text, x - side * width / 2, y, maxWidth, input.color(ink.label()));
        }
    }

    /** Draws the label around a point, in two lines if it is long. */
    void paintWrappedLabel(Graphics2D g, StyleInput input, double x, double y, double maxWidth) {
        if (input.get(ClassicParts.SHOW_LABEL)) {
            ClassicParts.wrappedCaption(g, input, input.get(reading.label()), x, y, maxWidth,
                    input.color(ink.label()));
        }
    }
}
