package com.nikipo.ardupilotoverlay.overlay.style.minimal;

import com.nikipo.ardupilotoverlay.overlay.style.BaseStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.NumberReading;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/** A ruler that slides below a fixed mark, with the exact number above it. */
final class MinimalRulerStyle extends BaseStyle {

    private static final String ID = "minimalRuler";
    private static final NumberProperty WIDTH = new NumberProperty(key(ID, "width"), "Width", 360.0, 120, 1600, 20,
            Section.LAYOUT);
    private static final NumberProperty DIVISIONS = new NumberProperty(key(ID, "divisions"), "Lines between numbers",
            5.0, 1, 10, 1, Section.SCALE);
    private static final FlagProperty NUMBERS = new FlagProperty(key(ID, "numbers"), "Scale numbers", true,
            Section.SCALE);
    private static final FlagProperty NEGATIVE = new FlagProperty(key(ID, "negative"), "Scale below zero", false,
            Section.SCALE);
    private static final NumberProperty NUMBER_SIZE = new NumberProperty(key(ID, "numberSize"), "Scale number size",
            20.0, 10, 60, 1, Section.TEXT);
    private static final ColorProperty LINES = new ColorProperty(key(ID, "lineColor"), "Scale", "#ffffffe6",
            Section.COLORS);
    private static final NumberProperty LINE_WIDTH = new NumberProperty(key(ID, "lineWidth"), "Line thickness", 2.0,
            1, 10, 1, Section.DETAILS);
    private static final NumberProperty LINE_HEIGHT = new NumberProperty(key(ID, "lineHeight"), "Line height", 18.0,
            4, 80, 2, Section.DETAILS);

    private static final double GAP = 16;
    private static final double MARK_WIDTH = 5;
    /** The mark is longer than the lines, so it stands out. */
    private static final double MARK_EXTRA = 10;

    private final NumberReading reading;
    private final MinimalText text;
    private final NumberProperty range;
    private final NumberProperty step;

    MinimalRulerStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Ruler", PanelLook.none());
        this.reading = subject.number();
        this.text = new MinimalText(ID, subject, 60, false);
        this.range = new NumberProperty(key(ID, "range"), "Visible range", 4 * subject.step(), 1, 100_000, 5,
                Section.SCALE, subject.number().usualUnit());
        this.step = new NumberProperty(key(ID, "step"), "Number every", subject.step(), 0.1, 10_000, 1, Section.SCALE,
                subject.number().usualUnit());
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(text.properties());
        all.addAll(List.of(WIDTH, LINES, MinimalDrawing.ACCENT, range, step, DIVISIONS, NUMBERS, NEGATIVE, NUMBER_SIZE,
                LINE_WIDTH, LINE_HEIGHT));
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return text.applies(property, input) && (property != NUMBER_SIZE || input.get(NUMBERS));
    }

    @Override
    protected Size contentSize(StyleInput input) {
        MinimalText.Block block = text.measure(input);
        double numbers = input.get(NUMBERS) ? GAP + text.scaleFont(input, input.get(NUMBER_SIZE)).capitalHeight() : 0;
        return new Size(Math.max(input.get(WIDTH), block.width),
                block.height + GAP + MARK_EXTRA + input.get(LINE_HEIGHT) + numbers);
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        MinimalText.Block block = text.measure(input);
        double width = contentSize(input).width();
        block.draw(g, 0, 0, width, 0.5);
        double top = block.height + GAP;
        double bottom = top + MARK_EXTRA + input.get(LINE_HEIGHT);
        double value = reading.value(input);
        Graphics2D scale = (Graphics2D) g.create();
        scale.translate((width - input.get(WIDTH)) / 2, bottom);
        if (Double.isFinite(value)) {
            paintScale(scale, input, value);
        } else {
            scale.setPaint(MinimalDrawing.fadingPaint(input.color(LINES), input.get(WIDTH)));
            scale.fill(new Rectangle2D.Double(0, -input.get(LINE_WIDTH), input.get(WIDTH), input.get(LINE_WIDTH)));
        }
        scale.dispose();
        g.setColor(input.color(MinimalDrawing.ACCENT));
        g.fill(new Rectangle2D.Double((width - MARK_WIDTH) / 2, top, MARK_WIDTH, bottom - top));
    }

    /** Draws lines upwards from 0 and numbers below. */
    private void paintScale(Graphics2D g, StyleInput input, double value) {
        double width = input.get(WIDTH);
        double unitsPerValue = width / input.get(range);
        Lettering font = text.scaleFont(input, input.get(NUMBER_SIZE));
        double major = input.get(step);
        // Wide ranges get fewer numbers instead of unreadable ones.
        while (major * unitsPerValue < 3 * input.get(NUMBER_SIZE)) {
            major *= 2;
        }
        int divisions = input.get(DIVISIONS).intValue();
        double minor = major / divisions;
        double half = input.get(range) / 2;
        double start = input.get(NEGATIVE) ? value - half : Math.max(0, value - half);
        for (long i = (long) Math.ceil(start / minor); i * minor <= value + half; i++) {
            double x = width / 2 + (i * minor - value) * unitsPerValue;
            boolean numbered = i % divisions == 0;
            Color color = Drawing.faded(input.color(LINES), MinimalDrawing.fade(x, width));
            double height = input.get(LINE_HEIGHT) * (numbered ? 1 : 0.55);
            g.setColor(color);
            g.fill(new Rectangle2D.Double(x - input.get(LINE_WIDTH) / 2, -height, input.get(LINE_WIDTH), height));
            if (numbered && input.get(NUMBERS)) {
                font.drawCentered(g, NumberReading.format(i * minor, major == Math.rint(major) ? 0 : 1), x,
                        GAP + font.capitalHeight() / 2, color);
            }
        }
    }
}
