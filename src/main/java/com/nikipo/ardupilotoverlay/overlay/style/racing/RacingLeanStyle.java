package com.nikipo.ardupilotoverlay.overlay.style.racing;

import com.nikipo.ardupilotoverlay.overlay.style.AttitudeReading;
import com.nikipo.ardupilotoverlay.overlay.style.AttitudeStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.NumberReading;
import com.nikipo.ardupilotoverlay.overlay.widget.Attitude;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.util.List;

/** A lean angle dial as on racing motorcycles: an arc that fills towards the lower wing, above a moving horizon. */
final class RacingLeanStyle extends AttitudeStyle {

    private static final String ID = "racingLean";
    private static final NumberProperty RANGE =
            new NumberProperty(key(ID, "range"), "Largest roll (°)", 60.0, 20, 180, 10, Section.SCALE);
    private static final NumberProperty LIMIT =
            new NumberProperty(key(ID, "limit"), "Limit zone from (°)", 45.0, 0, 180, 5, Section.SCALE);
    private static final NumberProperty SEGMENTS =
            new NumberProperty(key(ID, "segments"), "Segments each side", 12.0, 3, 30, 1, Section.DETAILS);
    private static final NumberProperty THICKNESS =
            new NumberProperty(key(ID, "thickness"), "Arc width", 26.0, 6, 40, 2, Section.DETAILS);
    private static final FlagProperty NUMBERS =
            new FlagProperty(key(ID, "numbers"), "Show roll and pitch as numbers", true, Section.CONTENT);
    private static final ColorProperty AIRCRAFT =
            new ColorProperty("aircraftColor", "Aircraft colour", RacingStyle.ORANGE, Section.COLORS);

    private static final double RADIUS = 200;
    /** Angle of both ends of the arc. */
    private static final double END = 62;
    private static final double HORIZON_RADIUS = 136;
    private static final double TEXT_BASELINE = 190;

    RacingLeanStyle(StyleCategory category) {
        super(category, ID, "Lean angle", RacingStyle.plate().hidden());
    }

    @Override
    protected List<StyleProperty<?>> styleProperties() {
        return List.of(NUMBERS, RacingStyle.ACCENT, RacingScale.LIMIT_COLOR, RacingStyle.TRACK, Drawing.TEXT,
                RacingStyle.LABEL_COLOR, AIRCRAFT, RANGE, LIMIT, SEGMENTS, THICKNESS, RacingStyle.FONT,
                RacingStyle.LABEL_SIZE, RacingSlant.ANGLE);
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        if (List.of(RacingStyle.ACCENT, RacingScale.LIMIT_COLOR, RacingStyle.TRACK, RANGE, LIMIT, SEGMENTS, THICKNESS)
                .contains(property)) {
            return input.get(ROLL_SCALE)
                    && (property != RacingScale.LIMIT_COLOR || input.get(LIMIT) < input.get(RANGE));
        }
        if (property == RacingStyle.LABEL_COLOR || property == RacingStyle.LABEL_SIZE
                || property == RacingSlant.ANGLE) {
            return input.get(NUMBERS);
        }
        return property != RacingStyle.FONT || input.get(NUMBERS) || input.get(ROLL_SCALE);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(2 * RADIUS, RADIUS + (input.get(NUMBERS) ? TEXT_BASELINE + 2 : HORIZON_RADIUS));
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        g.translate(RADIUS, RADIUS);
        Attitude attitude = AttitudeReading.attitude(input);
        Color lines = input.color(Drawing.TEXT);
        if (input.get(ROLL_SCALE)) {
            paintArc(g, input, attitude == null ? 0 : attitude.roll());
        }
        if (attitude != null) {
            double unitsPerDegree = 2 * HORIZON_RADIUS / input.get(PITCH_RANGE);
            paintHorizon(g, input, attitude, unitsPerDegree, lines);
            paintPitchLines(g, input, unitsPerDegree, 34, 0, HORIZON_RADIUS - 38, 18, lines);
        }
        paintWings(g, input.color(AIRCRAFT));
        if (input.get(NUMBERS)) {
            paintNumbers(g, input, attitude);
        }
    }

    private static void paintArc(Graphics2D g, StyleInput input, double roll) {
        int count = input.get(SEGMENTS).intValue();
        double range = input.get(RANGE);
        double step = END / count;
        Lettering font = Lettering.of(input.get(RacingStyle.FONT), 24);
        for (int side : new int[]{-1, 1}) {
            Graphics2D half = (Graphics2D) g.create();
            half.scale(side, 1);
            for (int i = 0; i < count; i++) {
                boolean limit = (i + 0.5) / count * range > input.get(LIMIT);
                Color lit = input.color(limit ? RacingScale.LIMIT_COLOR : RacingStyle.ACCENT);
                Color unlit = limit ? Drawing.faded(lit, 0.5) : input.color(RacingStyle.TRACK);
                double thickness = input.get(THICKNESS) * (0.35 + 0.65 * i / count);
                double from = (i + 0.3) * step;
                RacingRing.segment(half, from, from + step * 0.72, RADIUS - thickness, RADIUS,
                        Drawing.mix(unlit, lit, side * roll / range * count - i));
            }
            half.dispose();
            for (int part = 1; part <= 2; part++) {
                double angle = side * END * part / 2;
                double radius = RADIUS - input.get(THICKNESS) - 18;
                font.drawCentered(g, NumberReading.format(range * part / 2, 0), RacingRing.x(angle, radius),
                        RacingRing.y(angle, radius), input.color(Drawing.TEXT));
            }
        }
    }

    /** Ends at an invisible circle, so that it never crosses the arc or the numbers. */
    private static void paintHorizon(Graphics2D g, StyleInput input, Attitude attitude, double unitsPerDegree,
                                     Color color) {
        double distance = attitude.pitch() * unitsPerDegree;
        if (Math.abs(distance) < HORIZON_RADIUS) {
            double half = Math.sqrt(HORIZON_RADIUS * HORIZON_RADIUS - distance * distance);
            Drawing.line(g, horizon(attitude, unitsPerDegree).createTransformedShape(
                    new Line2D.Double(-half, 0, half, 0)), color, input.get(LINE_WIDTH) * 1.6);
        }
    }

    /** The fixed aircraft: two blades and a dot. */
    private static void paintWings(Graphics2D g, Color color) {
        Path2D wings = new Path2D.Double();
        for (int side : new int[]{-1, 1}) {
            wings.moveTo(side * 74, -5);
            wings.lineTo(side * 134, -2);
            wings.lineTo(side * 134, 2);
            wings.lineTo(side * 81, 5);
            wings.closePath();
        }
        wings.append(new Ellipse2D.Double(-6, -6, 12, 12), false);
        g.setColor(color);
        g.fill(wings);
    }

    private static void paintNumbers(Graphics2D g, StyleInput input, Attitude attitude) {
        Graphics2D slanted = RacingSlant.slanted(g, input, 0, TEXT_BASELINE);
        RacingAngles.paintRoll(slanted, input, attitude, -72, 0, 56);
        RacingAngles.paintPitch(slanted, input, attitude, 72, 0, 56);
        slanted.dispose();
    }
}
