package com.nikipo.ardupilotoverlay.overlay.style.cockpit;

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
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

/** A vertical scale that moves behind a fixed value box, as speed and altitude are shown in cockpits. */
final class TapeStyle extends CockpitStyle {

    private static final String ID = "tape";
    private static final NumberProperty HEIGHT =
            new NumberProperty("tape.height", "Height", 430.0, 200, 1000, 10, Section.LAYOUT);
    private static final ColorProperty BOX =
            new ColorProperty("tape.box", "Value box", "#05090fe6", Section.COLORS);
    private static final NumberProperty VALUE_SIZE =
            new NumberProperty(key(ID, "valueSize"), "Value size", 42.0, 20, 56, 2, Section.TEXT);
    private static final NumberProperty NUMBER_SIZE =
            new NumberProperty(key(ID, "numberSize"), "Scale number size", 25.0, 14, 40, 1, Section.TEXT);
    private static final NumberProperty DIVISIONS =
            new NumberProperty(key(ID, "divisions"), "Marks per number", 5.0, 1, 10, 1, Section.SCALE);
    private static final FlagProperty SHOW_LIMIT =
            new FlagProperty(key(ID, "showLimit"), "Mark a limit", false, Section.DETAILS);
    private static final ColorProperty LIMIT_COLOR =
            new ColorProperty(key(ID, "limitColor"), "Above the limit", "#f2b544ff", Section.COLORS);

    private static final double WIDTH = 176;
    private static final double BOX_HEIGHT = 62;
    private static final double LABEL_HEIGHT = 40;
    private static final double TICK = 22;
    private static final double NOTCH = 13;

    private final ChoiceProperty side;
    private final NumberProperty range;
    private final NumberProperty step;
    private final FlagProperty belowZero;
    private final NumberProperty limit;

    TapeStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Moving tape", PanelLook.box(GLASS, 8, 0), subject);
        this.side = new ChoiceProperty("tape.side", "Scale side", subject.right() ? "Left" : "Right",
                List.of("Left", "Right"), Section.DETAILS);
        this.range = new NumberProperty("tape.range", "Visible range",
                5 * subject.step(), 1, 10_000, 10, Section.SCALE, subject.number().usualUnit());
        this.step = new NumberProperty("tape.step", "Number every", subject.step(), 1, 10_000, 5, Section.SCALE,
                subject.number().usualUnit());
        // Only heights, which are the scales on the right, go below zero.
        this.belowZero = new FlagProperty(key(ID, "belowZero"), "Scale below zero", subject.right(), Section.SCALE);
        this.limit = new NumberProperty(key(ID, "limit"), "Limit", 0.6 * subject.max(),
                -10_000, 10_000, 5, Section.SCALE, subject.number().usualUnit());
    }

    @Override
    List<StyleProperty<?>> instrumentProperties() {
        return List.of(HEIGHT, VALUE_SIZE, NUMBER_SIZE, BOX, ACCENT, range, step, DIVISIONS, belowZero,
                side, SHOW_LIMIT, limit, LIMIT_COLOR);
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return property != limit && property != LIMIT_COLOR ? super.contentApplies(property, input)
                : input.get(SHOW_LIMIT);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(WIDTH, input.get(HEIGHT) + 2 * LABEL_HEIGHT);
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        double height = input.get(HEIGHT);
        boolean right = input.get(side).equals("Right");
        g.translate(WIDTH / 2, LABEL_HEIGHT + height / 2);
        paintScale(g, input, height, right ? 1 : -1);
        paintBox(g, input, right ? 1 : -1);

        Color small = input.color(LABEL_COLOR);
        String label = label(input);
        labelLettering(label, 20, WIDTH - 20).drawCentered(g, label, 0, -height / 2 - LABEL_HEIGHT / 2 + 2, small);
        String unit = reading.unit(input);
        labelLettering(unit, 22, WIDTH - 20).drawCentered(g, unit, 0, height / 2 + LABEL_HEIGHT / 2 - 2, small);
    }

    /** @param out 1 when the scale is on the right, or -1; the notch of the box points at the scale */
    private void paintBox(Graphics2D g, StyleInput input, int out) {
        double back = -out * WIDTH / 2;
        double tip = out * (WIDTH / 2 - TICK - 5);
        double shoulder = tip - out * NOTCH;
        double half = BOX_HEIGHT / 2;
        g.setColor(input.color(BOX));
        g.fill(polygon(back, -half, shoulder, -half, shoulder, -NOTCH, tip, 0, shoulder, NOTCH, shoulder, half,
                back, half));
        Drawing.pointer(g, tip, 0, NOTCH, out * 90, input.color(ACCENT));
        double room = Math.abs(shoulder - back) - 18;
        valueLettering(input, input.get(VALUE_SIZE), room)
                .drawCentered(g, reading.text(input), (back + shoulder) / 2, 0, input.color(TEXT));
    }

    private void paintScale(Graphics2D g, StyleInput input, double height, int out) {
        double value = reading.value(input);
        if (!Double.isFinite(value)) {
            return;
        }
        double unitsPerValue = height / input.get(range);
        // Wide ranges get fewer numbers instead of unreadable ones.
        double major = input.get(step);
        while (major * unitsPerValue < 34) {
            major *= 2;
        }
        int divisions = input.get(DIVISIONS).intValue();
        double minor = major / divisions;
        Lettering font = lettering(input, input.get(NUMBER_SIZE));
        double edge = out * (WIDTH / 2 - 1);
        double inner = edge - out * TICK;
        long first = (long) Math.ceil((value - input.get(range) / 2) / minor);
        long last = (long) Math.floor((value + input.get(range) / 2) / minor);
        if (!input.get(belowZero)) {
            first = Math.max(0, first);
        }
        for (long i = first; i <= last; i++) {
            double y = (value - i * minor) * unitsPerValue;
            boolean numbered = i % divisions == 0;
            // Softly appears at the ends.
            Color color = Drawing.faded(input.color(TEXT), Math.min(1, (height / 2 - Math.abs(y)) / (0.16 * height)));
            Drawing.line(g, new Line2D.Double(edge - out, y, numbered ? inner : edge - out * TICK / 2, y),
                    color, numbered ? 3 : 2);
            // Numbers must not touch the value box.
            if (numbered && Math.abs(y) > (BOX_HEIGHT + font.capitalHeight()) / 2 + 5) {
                String text = NumberReading.format(i * minor, major == Math.rint(major) ? 0 : 1);
                double x = inner - out * 11 - (out > 0 ? font.width(text) : 0);
                font.draw(g, text, x, y + font.capitalHeight() / 2, color);
            }
        }
        if (input.get(SHOW_LIMIT)) {
            double y = Math.min(height / 2, (value - input.get(limit)) * unitsPerValue);
            if (y > -height / 2) {
                g.setColor(input.color(LIMIT_COLOR));
                g.fill(new Rectangle2D.Double(out > 0 ? edge - 7 : edge, -height / 2, 7, y + height / 2));
            }
        }
    }
}
