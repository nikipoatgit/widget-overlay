package com.nikipo.ardupilotoverlay.overlay.style.hud;

import com.nikipo.ardupilotoverlay.overlay.style.AttitudeReading;
import com.nikipo.ardupilotoverlay.overlay.style.AttitudeStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.Reading;
import com.nikipo.ardupilotoverlay.overlay.widget.Attitude;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ChoiceProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.util.List;

/** Thin lines without a background across the middle of the video, like a pilot's head-up display. */
final class HudStyle extends AttitudeStyle {

    private static final NumberProperty WIDTH =
            new NumberProperty("hudWidth", "Width", 1000.0, 300, 1900, 20, Section.LAYOUT);
    private static final NumberProperty HEIGHT =
            new NumberProperty("hudHeight", "Height", 660.0, 200, 1050, 20, Section.LAYOUT);
    private static final NumberProperty GAP =
            new NumberProperty("hudGap", "Centre gap", 110.0, 0, 300, 10, Section.DETAILS);
    private static final NumberProperty RUNG =
            new NumberProperty("hud.rung", "Pitch line length", 80.0, 30, 300, 10, Section.DETAILS);
    private static final ChoiceProperty AIRCRAFT = new ChoiceProperty("hud.aircraft", "Aircraft symbol",
            "Circle with wings", List.of("Circle with wings", "Wings", "Cross"), Section.DETAILS);
    private static final ChoiceProperty FONT =
            new ChoiceProperty("hud.font", "Font", HudLook.FONT, Lettering.NAMES, Section.TEXT);
    private static final NumberProperty NUMBER_SIZE =
            new NumberProperty("hud.numberSize", "Pitch number size", 24.0, 14, 60, 2, Section.TEXT);
    private static final ColorProperty MARKS = Drawing.accent(HudLook.WHITE);

    /** Height at the top that belongs to the roll scale. */
    private static final double ROLL_ROOM = 74;

    HudStyle(StyleCategory category) {
        super(category, "hud", "HUD lines", PanelLook.none());
    }

    @Override
    protected List<StyleProperty<?>> styleProperties() {
        return List.of(WIDTH, HEIGHT, HudLook.COLOR, MARKS, GAP, RUNG, AIRCRAFT, FONT, NUMBER_SIZE);
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return property != FONT && property != NUMBER_SIZE || input.get(PITCH_NUMBERS);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(input.get(WIDTH), input.get(HEIGHT));
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        double halfWidth = input.get(WIDTH) / 2;
        double halfHeight = input.get(HEIGHT) / 2;
        boolean known = AttitudeReading.attitude(input) != null;
        Color lines = Drawing.faded(input.color(HudLook.COLOR), known ? 1 : 0.4);
        g.translate(halfWidth, halfHeight);

        paintLadder(g, input, halfWidth, halfHeight, lines);
        if (input.get(ROLL_SCALE)) {
            paintRollScale(g, input, halfHeight - 4, 45, lines, Drawing.faded(input.color(MARKS), known ? 1 : 0));
        }
        paintSymbol(g, input.get(AIRCRAFT), input.color(MARKS), input.get(LINE_WIDTH) + 1);
        if (!known) {
            Lettering.of(HudLook.FONT, 52).drawCentered(g, Reading.MISSING, 0, 64, input.color(HudLook.COLOR));
        }
    }

    /** The horizon and the pitch lines, which move together. */
    private static void paintLadder(Graphics2D g, StyleInput input, double halfWidth, double halfHeight,
                                    Color color) {
        Attitude attitude = attitude(input);
        double unitsPerDegree = 2 * halfHeight / input.get(PITCH_RANGE);
        double gap = input.get(GAP);
        double lineWidth = input.get(LINE_WIDTH);
        double top = input.get(ROLL_SCALE) ? halfHeight - ROLL_ROOM : halfHeight;
        Graphics2D sky = (Graphics2D) g.create();
        sky.transform(horizon(attitude, unitsPerDegree));

        double[] ends = HudLook.horizonEnds(attitude, unitsPerDegree, halfWidth - 10, top);
        double left = AttitudeStyle.balanced(-ends[0], ends[1]);
        double right = AttitudeStyle.balanced(ends[1], -ends[0]);
        if (left > gap) {
            HudLook.line(sky, -left, 0, -gap, 0, color, lineWidth);
        }
        if (right > gap) {
            HudLook.line(sky, gap, 0, right, 0, color, lineWidth);
        }
        int step = input.get(PITCH_STEP).intValue();
        for (int pitch = step; pitch <= 90; pitch += step) {
            for (int angle : new int[]{pitch, -pitch}) {
                // Lines get paler before they reach the roll scale or the lower edge.
                double distance = Math.abs(angle - attitude.pitch()) * unitsPerDegree;
                double strength = Math.min(1, (top - 14 - distance) / 40);
                if (strength > 0) {
                    paintRung(sky, input, angle, -angle * unitsPerDegree, Drawing.faded(color, strength));
                }
            }
        }
        sky.dispose();
    }

    /** Lines above the horizon are solid and those below dashed. Their ends point to the horizon. */
    private static void paintRung(Graphics2D g, StyleInput input, int angle, double y, Color color) {
        double lineWidth = input.get(LINE_WIDTH);
        double inner = input.get(GAP);
        double outer = inner + input.get(RUNG);
        Lettering font = Lettering.of(input.get(FONT), input.get(NUMBER_SIZE));
        for (int side : new int[]{-1, 1}) {
            if (angle > 0) {
                HudLook.line(g, side * inner, y, side * outer, y, color, lineWidth);
            } else {
                HudLook.dashed(g, side * inner, side * outer, y, 3, color, lineWidth);
            }
            HudLook.line(g, side * outer, y, side * outer, y + Math.signum(angle) * 12, color, lineWidth);
            if (input.get(PITCH_NUMBERS)) {
                String number = String.valueOf(angle);
                font.drawCentered(g, number, side * (outer + 16 + font.width("-00") / 2), y, color);
            }
        }
    }

    private static void paintSymbol(Graphics2D g, String symbol, Color color, double lineWidth) {
        switch (symbol) {
            case "Wings" -> paintAircraft(g, 70, color, lineWidth);
            case "Cross" -> {
                HudLook.line(g, -26, 0, 26, 0, color, lineWidth);
                HudLook.line(g, 0, -26, 0, 26, color, lineWidth);
            }
            default -> {
                Drawing.line(g, new Ellipse2D.Double(-13, -13, 26, 26), color, lineWidth);
                HudLook.line(g, -50, 0, -13, 0, color, lineWidth);
                HudLook.line(g, 13, 0, 50, 0, color, lineWidth);
                HudLook.line(g, 0, -30, 0, -13, color, lineWidth);
            }
        }
    }
}
