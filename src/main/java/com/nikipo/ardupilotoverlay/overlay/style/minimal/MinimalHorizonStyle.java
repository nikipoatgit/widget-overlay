package com.nikipo.ardupilotoverlay.overlay.style.minimal;

import com.nikipo.ardupilotoverlay.overlay.style.AttitudeReading;
import com.nikipo.ardupilotoverlay.overlay.style.AttitudeStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.util.List;

/** One long horizon line that tilts behind a small fixed mark. */
final class MinimalHorizonStyle extends AttitudeStyle {

    private static final String ID = "minimalHorizon";
    private static final NumberProperty WIDTH = new NumberProperty(key(ID, "width"), "Width", 760.0, 200, 1800, 20,
            Section.LAYOUT);
    private static final NumberProperty HEIGHT = new NumberProperty(key(ID, "height"), "Height", 420.0, 150, 1050, 10,
            Section.LAYOUT);
    private static final ColorProperty LINES = new ColorProperty(key(ID, "lineColor"), "Horizon", "#ffffffff",
            Section.COLORS);
    private static final NumberProperty GAP = new NumberProperty(key(ID, "gap"), "Gap in the middle", 180.0, 0, 800, 10,
            Section.DETAILS);
    private static final NumberProperty MARK_SIZE = new NumberProperty(key(ID, "markSize"), "Aircraft size", 100.0,
            20, 400, 10, Section.DETAILS);
    private static final FlagProperty GROUND = new FlagProperty(key(ID, "ground"), "Hooks towards the ground", true,
            Section.DETAILS);

    private static final double HOOK = 14;

    MinimalHorizonStyle(StyleCategory category) {
        super(category, ID, "Horizon line", PanelLook.none());
    }

    @Override
    protected List<StyleProperty<?>> styleProperties() {
        return List.of(WIDTH, HEIGHT, LINES, MinimalDrawing.ACCENT, MinimalAttitude.PITCH_LINES, GAP, MARK_SIZE,
                GROUND);
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return MinimalAttitude.applies(property, input);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(input.get(WIDTH), input.get(HEIGHT));
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        double halfWidth = input.get(WIDTH) / 2;
        double halfHeight = input.get(HEIGHT) / 2;
        g.translate(halfWidth, halfHeight);
        Color lines = input.color(LINES);
        if (AttitudeReading.attitude(input) != null) {
            double unitsPerDegree = input.get(HEIGHT) / input.get(PITCH_RANGE);
            paintHorizon(g, input, halfWidth - HOOK, halfHeight - HOOK, unitsPerDegree);
            if (input.get(MinimalAttitude.PITCH_LINES)) {
                paintPitchLines(g, input, unitsPerDegree, 90, 50, halfHeight - 70, 20, lines);
            }
        }
        if (input.get(ROLL_SCALE)) {
            double radius = Math.min(halfWidth, halfHeight) - 4;
            Drawing.arc(g, radius, -60, 120, 2, BasicStroke.CAP_ROUND, Drawing.faded(lines, 0.5));
            MinimalAttitude.paintRollDots(g, input, radius, lines);
        }
        MinimalAttitude.paintMark(g, input, input.get(MARK_SIZE));
        paintMissingValue(g, input, 60, lines);
    }

    /** Ends inside an ellipse, so that it stays in the widget at any angle. */
    private static void paintHorizon(Graphics2D g, StyleInput input, double halfWidth, double halfHeight,
                                     double unitsPerDegree) {
        AffineTransform horizon = horizon(attitude(input), unitsPerDegree);
        Color color = input.color(LINES);
        Line2D line = MinimalDrawing.chord(horizon, halfWidth, halfHeight);
        if (line == null) {
            // Points to where the horizon went.
            Point2D away = horizon.transform(new Point2D.Double(0, 0), null);
            double angle = Math.toDegrees(Math.atan2(away.getX(), -away.getY()));
            Graphics2D arrow = (Graphics2D) g.create();
            arrow.rotate(Math.toRadians(angle));
            Drawing.line(arrow, new Line2D.Double(0, -60, 0, -90), color, input.get(LINE_WIDTH));
            Drawing.pointer(arrow, 0, -110, 22, 0, color);
            arrow.dispose();
            return;
        }
        Graphics2D sky = (Graphics2D) g.create();
        sky.transform(horizon);
        double gap = input.get(GAP) / 2;
        for (int side : new int[]{-1, 1}) {
            double end = side < 0 ? line.getX1() : line.getX2();
            if (side * end > gap) {
                Path2D half = new Path2D.Double();
                half.moveTo(end, 0);
                half.lineTo(side * gap, 0);
                if (input.get(GROUND)) {
                    half.lineTo(side * gap, HOOK);
                }
                Drawing.line(sky, half, color, input.get(LINE_WIDTH));
            }
        }
        sky.dispose();
    }
}
