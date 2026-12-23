package com.nikipo.ardupilotoverlay.overlay.style.racing;

import com.nikipo.ardupilotoverlay.overlay.style.AttitudeReading;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.NumberReading;
import com.nikipo.ardupilotoverlay.overlay.widget.Attitude;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.util.ArrayList;
import java.util.List;

/** A dot in a target, as racing displays show forces: it moves to the lower wing and up with the nose. */
final class RacingBallStyle extends RacingStyle {

    private static final String ID = "racingBall";
    private static final NumberProperty RANGE =
            new NumberProperty(key(ID, "range"), "Outer ring (°)", 40.0, 10, 90, 5, Section.SCALE);
    private static final NumberProperty RINGS =
            new NumberProperty(key(ID, "rings"), "Rings", 2.0, 1, 5, 1, Section.DETAILS);
    private static final NumberProperty LINE =
            new NumberProperty(key(ID, "line"), "Ring line width", 2.5, 1, 8, 0.5, Section.DETAILS);
    private static final NumberProperty DOT =
            new NumberProperty(key(ID, "dot"), "Dot size", 24.0, 8, 60, 2, Section.DETAILS);
    private static final FlagProperty TRAIL =
            new FlagProperty(key(ID, "trail"), "Line from the middle", true, Section.DETAILS);
    private static final FlagProperty NUMBERS =
            new FlagProperty(key(ID, "numbers"), "Show roll and pitch as numbers", true, Section.CONTENT);
    private static final FlagProperty RING_NUMBER =
            new FlagProperty(key(ID, "ringNumber"), "Show angle of the ring", true, Section.SCALE);

    private static final double RADIUS = 86;
    private static final double TEXT_SIZE = 56;
    private static final double TEXT_WIDTH = 142;
    private static final double ROW_GAP = 24;

    RacingBallStyle(StyleCategory category) {
        super(category, ID, "Tilt target", plate());
    }

    @Override
    protected List<StyleProperty<?>> styleProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(List.of(NUMBERS, ACCENT, TRACK, Drawing.TEXT, LABEL_COLOR, RANGE,
                RING_NUMBER, RINGS, LINE, DOT, TRAIL, LABEL_SIZE));
        all.addAll(AttitudeReading.adjustments());
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        if (property == LABEL_COLOR) {
            return input.get(NUMBERS) || input.get(RING_NUMBER);
        }
        return property != LABEL_SIZE && property != Drawing.TEXT && property != FONT || input.get(NUMBERS);
    }

    @Override
    Size uprightSize(StyleInput input) {
        return new Size(2 * RADIUS + (input.get(NUMBERS) ? TEXT_WIDTH : 0), 2 * RADIUS);
    }

    @Override
    void paintUpright(Graphics2D g, StyleInput input) {
        Attitude attitude = AttitudeReading.attitude(input);
        Graphics2D slanted = RacingSlant.upright(g, input, RADIUS, RADIUS);
        Graphics2D ball = Drawing.unflipped(slanted, 0, 0);
        slanted.dispose();
        paintTarget(ball, input);
        if (attitude != null) {
            paintDot(ball, input, attitude);
        }
        ball.dispose();
        if (input.get(NUMBERS)) {
            double x = 2 * RADIUS + 0.55 * TEXT_WIDTH;
            double height = RacingAngles.height(input, TEXT_SIZE);
            double first = RADIUS - ROW_GAP / 2;
            RacingAngles.paintRoll(g, input, attitude, x, first, TEXT_SIZE);
            RacingAngles.paintPitch(g, input, attitude, x, first + ROW_GAP + height, TEXT_SIZE);
        }
    }

    private static void paintTarget(Graphics2D g, StyleInput input) {
        Color color = input.color(TRACK);
        double line = input.get(LINE);
        double outer = RADIUS - line / 2;
        int rings = input.get(RINGS).intValue();
        for (int i = 1; i <= rings; i++) {
            double radius = outer * i / rings;
            Drawing.line(g, new Ellipse2D.Double(-radius, -radius, 2 * radius, 2 * radius), color, line);
        }
        Drawing.line(g, new Line2D.Double(-outer, 0, outer, 0), color, line);
        Drawing.line(g, new Line2D.Double(0, -outer, 0, outer), color, line);
        if (input.get(RING_NUMBER)) {
            Lettering.label(17).drawCentered(g, NumberReading.format(input.get(RANGE), 0) + "°",
                    0.45 * outer, -0.62 * outer, input.color(LABEL_COLOR));
        }
    }

    /** Angles beyond the outer ring stay at its edge. */
    private static void paintDot(Graphics2D g, StyleInput input, Attitude attitude) {
        double size = input.get(DOT);
        double farthest = RADIUS - size / 2;
        double x = attitude.roll() / input.get(RANGE) * RADIUS;
        double y = -attitude.pitch() / input.get(RANGE) * RADIUS;
        double shrink = Math.min(1, farthest / Math.max(1, Math.hypot(x, y)));
        Color color = input.color(ACCENT);
        if (input.get(TRAIL)) {
            Drawing.line(g, new Line2D.Double(0, 0, x * shrink, y * shrink), color, 2 * input.get(LINE));
        }
        g.setColor(color);
        g.fill(new Ellipse2D.Double(x * shrink - size / 2, y * shrink - size / 2, size, size));
    }
}
