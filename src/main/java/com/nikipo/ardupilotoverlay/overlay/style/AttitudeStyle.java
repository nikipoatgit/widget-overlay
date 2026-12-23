package com.nikipo.ardupilotoverlay.overlay.style;

import com.nikipo.ardupilotoverlay.overlay.widget.Attitude;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;

/** The parts that graphical roll and pitch styles have in common. */
public abstract class AttitudeStyle extends BaseStyle {

    public static final NumberProperty LINE_WIDTH =
            new NumberProperty("lineWidth", "Line width", 3.0, 1, 12, 1, Section.DETAILS);
    public static final NumberProperty PITCH_RANGE =
            new NumberProperty("pitchRange", "Visible pitch (°)", 50.0, 10, 180, 10, Section.SCALE);
    public static final NumberProperty PITCH_STEP =
            new NumberProperty("pitchStep", "Pitch line every (°)", 10.0, 5, 45, 5, Section.DETAILS);
    public static final FlagProperty PITCH_NUMBERS =
            new FlagProperty("pitchNumbers", "Pitch numbers", true, Section.DETAILS);
    public static final FlagProperty ROLL_SCALE = new FlagProperty("rollScale", "Roll scale", true, Section.DETAILS);

    private static final int[] ROLL_MARKS = {-60, -45, -30, -20, -10, 0, 10, 20, 30, 45, 60};

    public AttitudeStyle(StyleCategory category, String id, String name, PanelLook look) {
        super(category, id, name, look);
    }

    @Override
    protected final boolean canFlip() {
        return false;
    }

    /** What the subclass offers, followed by the settings all attitude styles share. */
    @Override
    protected final List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(styleProperties());
        all.addAll(List.of(LINE_WIDTH, PITCH_RANGE, PITCH_STEP, PITCH_NUMBERS, ROLL_SCALE));
        all.addAll(AttitudeReading.adjustments());
        return all;
    }

    protected abstract List<StyleProperty<?>> styleProperties();

    /** Without a value the aircraft is drawn level. */
    public static Attitude attitude(StyleInput input) {
        Attitude attitude = AttitudeReading.attitude(input);
        return attitude == null ? new Attitude(0, 0) : attitude;
    }

    /** Moves the horizon from the origin to where the pilot sees it: opposite to roll, and down when pitching up. */
    public static AffineTransform horizon(Attitude attitude, double unitsPerDegree) {
        AffineTransform transform = AffineTransform.getRotateInstance(Math.toRadians(-attitude.roll()));
        transform.translate(0, attitude.pitch() * unitsPerDegree);
        return transform;
    }

    /**
     * Draws the pitch lines around the origin, or nothing without a value.
     *
     * @param gap         empty space on each side of the middle
     * @param maxDistance how far from the middle lines may be
     */
    protected static void paintPitchLines(Graphics2D g, StyleInput input, double unitsPerDegree, double halfLength,
                                          double gap, double maxDistance, double textSize, Color color) {
        if (AttitudeReading.attitude(input) == null) {
            return;
        }
        Attitude attitude = attitude(input);
        Graphics2D sky = (Graphics2D) g.create();
        sky.transform(horizon(attitude, unitsPerDegree));
        Lettering font = Lettering.modern(textSize);
        double width = input.get(LINE_WIDTH);
        int step = input.get(PITCH_STEP).intValue();
        for (int pitch = step; pitch <= 90; pitch += step) {
            for (int angle : new int[]{pitch, -pitch}) {
                if (Math.abs(angle - attitude.pitch()) * unitsPerDegree > maxDistance) {
                    continue;
                }
                double y = -angle * unitsPerDegree;
                // The ends bend towards the horizon.
                double hook = gap > 0 ? Math.signum(angle) * 12 : 0;
                for (int side : new int[]{-1, 1}) {
                    Path2D line = new Path2D.Double();
                    line.moveTo(side * gap, y);
                    line.lineTo(side * halfLength, y);
                    line.lineTo(side * halfLength, y + hook);
                    Drawing.line(sky, line, color, width);
                    double numberX = side * (halfLength + textSize * 1.1);
                    double strength = awayFromWings(sky, g, numberX, y, textSize);
                    if (input.get(PITCH_NUMBERS) && strength > 0) {
                        font.drawCentered(sky, String.valueOf(Math.abs(angle)), numberX, y,
                                Drawing.faded(color, strength));
                    }
                }
            }
        }
        sky.dispose();
    }

    /** Numbers fade out while they pass the wings of the fixed aircraft symbol, from 0 to 1. */
    private static double awayFromWings(Graphics2D sky, Graphics2D fixed, double x, double y, double textSize) {
        Point2D middle = fixed.getTransform().transform(new Point2D.Double(), null);
        Point2D point = sky.getTransform().transform(new Point2D.Double(x, y), null);
        double distance = Math.abs(point.getY() - middle.getY()) / fixed.getTransform().getScaleY() / textSize;
        return Math.max(0, Math.min(1, 2 * (distance - 0.8)));
    }

    /**
     * How far a line reaches to one side, so that both sides look equally long. Only when the other side
     * has almost no room does the line reach further.
     */
    public static double balanced(double end, double other) {
        double rest = Math.max(0, Math.min(1, (90 - other) / 50));
        return Math.min(end, other + (end - other) * rest);
    }

    /**
     * Draws a fixed scale around the origin, with a pointer that always shows straight up in the real world.
     * Without a value there is no pointer.
     *
     * @param end angle of the last mark on each side
     */
    protected static void paintRollScale(Graphics2D g, StyleInput input, double radius, int end,
                                         Color color, Color pointerColor) {
        double width = input.get(LINE_WIDTH);
        for (int mark : ROLL_MARKS) {
            if (Math.abs(mark) > end) {
                continue;
            }
            double length = mark % 30 == 0 ? 18 : 10;
            Drawing.line(g, AffineTransform.getRotateInstance(Math.toRadians(mark)).createTransformedShape(
                    new Line2D.Double(0, -radius, 0, -radius + length)), color, width);
        }
        if (AttitudeReading.attitude(input) == null) {
            return;
        }
        Graphics2D rotated = (Graphics2D) g.create();
        rotated.rotate(Math.toRadians(-attitude(input).roll()));
        Drawing.pointer(rotated, 0, -radius + 24, 17, 0, pointerColor);
        rotated.dispose();
    }

    /** Draws the fixed aircraft symbol at the origin. */
    protected static void paintAircraft(Graphics2D g, double halfWidth, Color color, double width) {
        for (int side : new int[]{-1, 1}) {
            Path2D wing = new Path2D.Double();
            wing.moveTo(side * halfWidth, 0);
            wing.lineTo(side * halfWidth * 0.45, 0);
            wing.lineTo(side * halfWidth * 0.25, halfWidth * 0.2);
            Drawing.line(g, wing, color, width);
        }
        g.setColor(color);
        g.fill(new Ellipse2D.Double(-width, -width, 2 * width, 2 * width));
    }

    protected static void paintMissingValue(Graphics2D g, StyleInput input, double y, Color color) {
        if (AttitudeReading.attitude(input) == null) {
            Lettering.modern(48).drawCentered(g, Reading.MISSING, 0, y, color);
        }
    }
}
