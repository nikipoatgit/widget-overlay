package com.nikipo.ardupilotoverlay.overlay.style.hud;

import com.nikipo.ardupilotoverlay.overlay.style.BaseStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Compass;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.NumberReading;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ChoiceProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

/** A level compass scale that slides past a fixed mark, with the heading below it. */
final class HudHeadingStyle extends BaseStyle {

    private static final String ID = "hudHeading";
    private static final NumberProperty WIDTH =
            new NumberProperty(key(ID, "width"), "Width", 660.0, 200, 1800, 20, Section.LAYOUT);
    private static final NumberProperty RANGE =
            new NumberProperty(key(ID, "range"), "Visible range (°)", 120.0, 30, 360, 10, Section.SCALE);
    private static final NumberProperty NUMBER_EVERY =
            new NumberProperty(key(ID, "step"), "Number every (°)", 30.0, 10, 90, 5, Section.SCALE);
    private static final NumberProperty NUMBER_SIZE =
            new NumberProperty(key(ID, "numberSize"), "Scale number size", 25.0, 14, 60, 2, Section.TEXT);
    private static final NumberProperty VALUE_SIZE =
            new NumberProperty(key(ID, "valueSize"), "Value size", 40.0, 16, 120, 2, Section.TEXT);
    private static final ChoiceProperty FONT =
            new ChoiceProperty(key(ID, "font"), "Font", HudLook.FONT, Lettering.NAMES, Section.TEXT);
    private static final FlagProperty SHOW_VALUE =
            new FlagProperty(key(ID, "value"), "Show value", true, Section.CONTENT);
    private static final ColorProperty MARK = Drawing.accent(HudLook.WHITE);

    private static final double TICK = 20;
    private static final double GAP = 12;
    private static final double MARK_SIZE = 14;
    private static final double BOX_PADDING = 13;

    private final NumberReading reading;

    HudHeadingStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Compass scale", PanelLook.none());
        this.reading = subject.number();
    }

    @Override
    protected boolean canFlip() {
        return false;
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(reading.properties());
        all.remove(reading.label());
        all.addAll(List.of(SHOW_VALUE, WIDTH, HudLook.COLOR, MARK, RANGE, NUMBER_EVERY, FONT, VALUE_SIZE, NUMBER_SIZE,
                HudLook.lineWidth()));
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return input.get(SHOW_VALUE) || property != VALUE_SIZE && property != reading.unit()
                && property != reading.decimals();
    }

    @Override
    protected Size contentSize(StyleInput input) {
        double scale = numbers(input).capitalHeight() + GAP + TICK + 4 + MARK_SIZE;
        return new Size(input.get(WIDTH), input.get(SHOW_VALUE) ? scale + 8 + boxHeight(input) : scale);
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        double value = reading.value(input);
        double ticksTop = numbers(input).capitalHeight() + GAP;
        g.translate(input.get(WIDTH) / 2, 0);
        if (Double.isFinite(value)) {
            paintScale(g, input, value, ticksTop);
        } else {
            HudLook.line(g, -input.get(WIDTH) / 2, ticksTop + TICK, input.get(WIDTH) / 2, ticksTop + TICK,
                    Drawing.faded(input.color(HudLook.COLOR), 0.4), input.get(HudLook.lineWidth()));
        }
        Drawing.pointer(g, 0, ticksTop + TICK + 4, MARK_SIZE, 0, input.color(MARK));
        if (input.get(SHOW_VALUE)) {
            HudValue shown = value(input);
            double boxWidth = shown.balancedWidth() + 2 * BOX_PADDING;
            double top = contentSize(input).height() - boxHeight(input);
            HudLook.bracket(g, -boxWidth / 2, top, boxWidth, boxHeight(input), 10, 0, input.color(HudLook.COLOR),
                    input.get(HudLook.lineWidth()));
            shown.drawCentered(g, 0, top + boxHeight(input) / 2, input.color(HudLook.COLOR),
                    input.color(HudLook.COLOR));
        }
    }

    private void paintScale(Graphics2D g, StyleInput input, double heading, double top) {
        double half = input.get(WIDTH) / 2;
        double unitsPerDegree = input.get(WIDTH) / input.get(RANGE);
        Lettering font = numbers(input);
        // Wide ranges get fewer numbers instead of unreadable ones.
        int step = input.get(NUMBER_EVERY).intValue();
        while (step * unitsPerDegree < 2.4 * input.get(NUMBER_SIZE)) {
            step *= 2;
        }
        int first = (int) Math.ceil((heading - input.get(RANGE) / 2) / 5);
        int last = (int) Math.floor((heading + input.get(RANGE) / 2) / 5);
        for (int i = first; i <= last; i++) {
            int degrees = i * 5;
            double x = (degrees - heading) * unitsPerDegree;
            Color color = HudLook.fading(input.color(HudLook.COLOR), x, half);
            double length = degrees % step == 0 ? TICK : degrees % 10 == 0 ? TICK * 0.6 : TICK * 0.3;
            HudLook.line(g, x, top + TICK - length, x, top + TICK, color, input.get(HudLook.lineWidth()));
            if (degrees % step == 0) {
                font.drawCentered(g, Compass.name(degrees), x, font.capitalHeight() / 2, color);
            }
        }
    }

    private static Lettering numbers(StyleInput input) {
        return Lettering.of(input.get(FONT), input.get(NUMBER_SIZE));
    }

    private HudValue value(StyleInput input) {
        return HudValue.of(reading, input, input.get(FONT), input.get(VALUE_SIZE), 3);
    }

    private double boxHeight(StyleInput input) {
        return value(input).height() + 2 * BOX_PADDING;
    }
}
