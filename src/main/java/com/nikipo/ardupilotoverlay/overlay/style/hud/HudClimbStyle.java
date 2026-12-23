package com.nikipo.ardupilotoverlay.overlay.style.hud;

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
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ChoiceProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

/** A line that grows up or down from zero, with the value travelling at its end. */
final class HudClimbStyle extends BaseStyle {

    private static final String ID = "hudClimb";
    private static final NumberProperty HEIGHT =
            new NumberProperty(key(ID, "height"), "Height", 200.0, 100, 600, 10, Section.LAYOUT);
    private static final NumberProperty BAR_WIDTH =
            new NumberProperty(key(ID, "barWidth"), "Bar width", 8.0, 2, 30, 1, Section.DETAILS);
    private static final NumberProperty DIVISIONS =
            new NumberProperty(key(ID, "divisions"), "Marks on each side", 5.0, 1, 10, 1, Section.SCALE);
    private static final FlagProperty NUMBERS =
            new FlagProperty(key(ID, "numbers"), "Scale numbers", true, Section.SCALE);
    private static final ColorProperty DOWN =
            new ColorProperty(key(ID, "down"), "Downwards", "#ffc857ff", Section.COLORS);

    private static final double NUMBER_SIZE = 21;
    private static final double TICK = 16;
    private static final double GAP = 12;
    private static final double TIP = 12;

    private final NumberReading reading;
    private final HudText text;
    private final Limits limits;
    private final ChoiceProperty side;

    HudClimbStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Climb line", PanelLook.none());
        this.reading = subject.number();
        this.text = new HudText(ID, subject, HudLook.GREEN, 38, true);
        this.limits = new Limits(subject);
        this.side = new ChoiceProperty(key(ID, "side"), "Value side", subject.right() ? "Left" : "Right",
                List.of("Left", "Right"), Section.LAYOUT);
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = text.properties();
        all.addAll(limits.properties());
        all.addAll(List.of(HEIGHT, DOWN, side, DIVISIONS, NUMBERS, BAR_WIDTH, HudLook.lineWidth()));
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return text.applies(property, input);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        double width = scaleRoom(input) + TICK + GAP + TIP + GAP + text.value(input).width();
        return new Size(Math.max(width, text.captionWidth(input)),
                text.captionHeight(input) + input.get(HEIGHT) + text.value(input).height());
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        Size size = contentSize(input);
        HudValue shown = text.value(input);
        double height = input.get(HEIGHT);
        // 1 if the value is on the right of the line.
        int direction = input.get(side).equals("Right") ? 1 : -1;
        text.paintCaption(g, input, 0, 0, size.width(), direction > 0 ? 0 : 1);
        g.translate(direction > 0 ? scaleRoom(input) : size.width() - scaleRoom(input),
                text.captionHeight(input) + shown.height() / 2);

        double value = reading.value(input);
        double zero = height * (1 - limits.fraction(input, 0));
        paintScale(g, input, zero, height, direction);

        double y = Double.isFinite(value) ? height * (1 - limits.fraction(input, value)) : zero;
        double barWidth = input.get(BAR_WIDTH);
        Color color = value < 0 ? input.color(DOWN) : text.color(input);
        if (Double.isFinite(value)) {
            g.setColor(color);
            g.fill(new Rectangle2D.Double(direction > 0 ? -barWidth : 0, Math.min(y, zero), barWidth,
                    Math.abs(y - zero)));
            Drawing.pointer(g, direction * (TICK + GAP), y, TIP, -direction * 90, color);
        }
        double start = TICK + GAP + TIP + GAP;
        shown.draw(g, direction > 0 ? start : -start - shown.width(), y, direction > 0 ? 0 : 1, text.color(input),
                text.labelColor(input));
    }

    private void paintScale(Graphics2D g, StyleInput input, double zero, double height, int direction) {
        double lineWidth = input.get(HudLook.lineWidth());
        Color color = text.color(input);
        int divisions = 2 * input.get(DIVISIONS).intValue();
        for (int i = 0; i <= divisions; i++) {
            double y = height * i / divisions;
            boolean end = i == 0 || i == divisions;
            HudLook.line(g, 0, y, direction * (end ? TICK : TICK * 0.5), y, color, lineWidth);
            if (end && input.get(NUMBERS)) {
                String number = limits.numberAt(input, i == 0 ? 1 : 0);
                numberFont(input).drawCentered(g, number,
                        -direction * (input.get(BAR_WIDTH) + GAP + numberFont(input).width(number) / 2), y,
                        text.labelColor(input));
            }
        }
        HudLook.line(g, 0, 0, 0, height, color, lineWidth);
        HudLook.line(g, -direction * input.get(BAR_WIDTH), zero, direction * TICK, zero, color, lineWidth + 1);
    }

    private double scaleRoom(StyleInput input) {
        return input.get(
                NUMBERS) ? input.get(BAR_WIDTH) + GAP + Math.max(numberFont(input).width(limits.numberAt(input, 0)),
                        numberFont(input).width(limits.numberAt(input, 1))) : input.get(BAR_WIDTH);
    }

    private Lettering numberFont(StyleInput input) {
        return Lettering.of(text.font(input), NUMBER_SIZE);
    }
}
