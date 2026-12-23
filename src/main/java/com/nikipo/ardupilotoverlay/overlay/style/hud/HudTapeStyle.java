package com.nikipo.ardupilotoverlay.overlay.style.hud;

import com.nikipo.ardupilotoverlay.overlay.style.BaseStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Icon;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.NumberReading;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ChoiceProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.List;

/** A vertical scale without a frame that slides past a bracket with the value. */
final class HudTapeStyle extends BaseStyle {

    private static final String ID = "hudTape";
    private static final NumberProperty HEIGHT =
            new NumberProperty(key(ID, "height"), "Height", 460.0, 200, 1000, 20, Section.LAYOUT);
    private static final NumberProperty WIDTH =
            new NumberProperty(key(ID, "width"), "Width", 210.0, 120, 400, 10, Section.LAYOUT);
    private static final FlagProperty NUMBERS =
            new FlagProperty(key(ID, "numbers"), "Scale numbers", true, Section.SCALE);
    private static final NumberProperty NUMBER_SIZE =
            new NumberProperty(key(ID, "numberSize"), "Scale number size", 25.0, 14, 60, 2, Section.TEXT);
    private static final NumberProperty DIVISIONS =
            new NumberProperty(key(ID, "divisions"), "Marks per number", 5.0, 1, 10, 1, Section.SCALE);

    private static final double TICK = 24;
    private static final double BOX_HEIGHT = 62;

    private final NumberReading reading;
    private final HudText text;
    private final ChoiceProperty side;
    private final NumberProperty range;
    private final NumberProperty step;
    private final NumberProperty lowest;

    HudTapeStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Sliding scale", PanelLook.none());
        this.reading = subject.number();
        this.text = new HudText(ID, subject, HudLook.GREEN, 42, true);
        this.side = new ChoiceProperty(key(ID, "side"), "Scale side", subject.right() ? "Left" : "Right",
                List.of("Left", "Right"), Section.LAYOUT);
        this.range = new NumberProperty(key(ID, "range"), "Visible range", 4 * subject.step(), 1, 10_000, 10,
                Section.SCALE, subject.number().usualUnit());
        this.step = new NumberProperty(key(ID, "step"), "Number every", subject.step(), 1, 10_000, 5, Section.SCALE,
                subject.number().usualUnit());
        // Heights can be below the start, but there is no speed below zero.
        this.lowest = new NumberProperty(key(ID, "lowest"), "Scale starts at",
                subject.icon() == Icon.ALTITUDE ? -1000.0 : subject.min(), -100_000, 100_000, 10, Section.SCALE,
                subject.number().usualUnit());
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = text.properties();
        all.addAll(List.of(WIDTH, HEIGHT, side, range, step, lowest, DIVISIONS, NUMBERS, NUMBER_SIZE,
                HudLook.lineWidth()));
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        if (property == NUMBER_SIZE) {
            return input.get(NUMBERS);
        }
        return text.applies(property, input);
    }

    /** As much room below as the label takes above, so the value is level with the middle of the video. */
    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(input.get(WIDTH), 2 * text.captionHeight(input) + input.get(HEIGHT));
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        double width = input.get(WIDTH);
        boolean right = input.get(side).equals("Right");
        text.paintCaption(g, input, 0, 0, width, right ? 0 : 1);

        g.translate(0, text.captionHeight(input) + input.get(HEIGHT) / 2);
        double value = reading.value(input);
        if (Double.isFinite(value)) {
            paintScale(g, input, value, right);
        }
        // The tip of the box touches the marks.
        double boxWidth = width - TICK - 16;
        double left = right ? 0 : width - boxWidth;
        HudLook.bracket(g, left, -BOX_HEIGHT / 2, boxWidth, BOX_HEIGHT, 16, right ? 1 : -1, text.color(input),
                input.get(HudLook.lineWidth()));
        text.fitting(input, boxWidth - 28).drawCentered(g, left + boxWidth / 2, 0, text.color(input),
                text.labelColor(input));
    }

    private void paintScale(Graphics2D g, StyleInput input, double value, boolean right) {
        double half = input.get(HEIGHT) / 2;
        double unitsPerValue = 2 * half / input.get(range);
        // Wide ranges get fewer numbers instead of unreadable ones.
        double major = input.get(step);
        while (major * unitsPerValue < 1.4 * input.get(NUMBER_SIZE)) {
            major *= 2;
        }
        int divisions = input.get(DIVISIONS).intValue();
        double minor = major / divisions;
        Lettering font = Lettering.of(text.font(input), input.get(NUMBER_SIZE));
        double edge = right ? input.get(WIDTH) : 0;
        double inward = right ? -1 : 1;
        long first = (long) Math.ceil(Math.max(input.get(lowest), value - input.get(range) / 2) / minor);
        long last = (long) Math.floor((value + input.get(range) / 2) / minor);
        for (long i = first; i <= last; i++) {
            double y = (value - i * minor) * unitsPerValue;
            boolean numbered = i % divisions == 0;
            Color color = HudLook.fading(text.color(input), y, half);
            HudLook.line(g, edge, y, edge + inward * (numbered ? TICK : TICK * 0.5), y, color,
                    input.get(HudLook.lineWidth()));
            // Numbers would run into the box with the value.
            double free = (Math.abs(y) - BOX_HEIGHT / 2 - font.capitalHeight() / 2 - 4) / 12;
            if (numbered && free > 0 && input.get(NUMBERS)) {
                String number = NumberReading.format(i * minor, major == Math.rint(major) ? 0 : 1);
                double x = right ? edge - TICK - 14 - font.width(number) : TICK + 14;
                font.draw(g, number, x, y + font.capitalHeight() / 2, Drawing.faded(color, Math.min(1, free)));
            }
        }
    }
}
