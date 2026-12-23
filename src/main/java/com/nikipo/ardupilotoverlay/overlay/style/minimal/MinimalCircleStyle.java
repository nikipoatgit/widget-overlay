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
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

/** A thin circle divided by the horizon, with the ground lightly filled. */
final class MinimalCircleStyle extends AttitudeStyle {

    private static final String ID = "minimalCircle";
    private static final NumberProperty DIAMETER = new NumberProperty(key(ID, "diameter"), "Diameter", 300.0, 100, 1000,
            10, Section.LAYOUT);
    private static final ColorProperty GROUND = new ColorProperty(key(ID, "ground"), "Ground", "#ffffff59",
            Section.COLORS);
    private static final ColorProperty LINES = new ColorProperty(key(ID, "lineColor"), "Circle and horizon",
            "#ffffffff", Section.COLORS);
    private static final NumberProperty MARK_SIZE = new NumberProperty(key(ID, "markSize"), "Aircraft size", 90.0,
            20, 400, 10, Section.DETAILS);

    /** Between the circle and the roll dots around it. */
    private static final double SCALE_ROOM = 34;

    MinimalCircleStyle(StyleCategory category) {
        super(category, ID, "Circle", PanelLook.disc("#0f172a99", 0).hidden());
    }

    @Override
    protected List<StyleProperty<?>> styleProperties() {
        return List.of(DIAMETER, GROUND, LINES, MinimalDrawing.ACCENT, MinimalAttitude.PITCH_LINES, MARK_SIZE);
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return MinimalAttitude.applies(property, input);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(input.get(DIAMETER), input.get(DIAMETER));
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        double half = input.get(DIAMETER) / 2;
        double line = input.get(LINE_WIDTH);
        double radius = half - line / 2 - (input.get(ROLL_SCALE) ? SCALE_ROOM : 0);
        Color lines = input.color(LINES);
        g.translate(half, half);
        if (AttitudeReading.attitude(input) != null) {
            paintHorizon(g, input, radius, lines);
        }
        Drawing.line(g, circle(radius), lines, line);
        if (input.get(ROLL_SCALE)) {
            MinimalAttitude.paintRollDots(g, input, half - 4, lines);
        }
        MinimalAttitude.paintMark(g, input, input.get(MARK_SIZE));
        paintMissingValue(g, input, radius / 2, lines);
    }

    private static void paintHorizon(Graphics2D g, StyleInput input, double radius, Color lines) {
        double unitsPerDegree = 2 * radius / input.get(PITCH_RANGE);
        AffineTransform horizon = horizon(attitude(input), unitsPerDegree);
        double far = radius * 100;
        Area ground = new Area(horizon.createTransformedShape(new Rectangle2D.Double(-far, 0, 2 * far, far)));
        ground.intersect(new Area(circle(radius)));
        g.setColor(input.color(GROUND));
        g.fill(ground);
        Line2D line = MinimalDrawing.chord(horizon, radius, radius);
        if (line != null) {
            Drawing.line(g, horizon.createTransformedShape(line), lines, input.get(LINE_WIDTH));
        }
        if (input.get(MinimalAttitude.PITCH_LINES)) {
            paintPitchLines(g, input, unitsPerDegree, radius * 0.24, 0, radius * 0.7, 18, lines);
        }
    }

    private static Ellipse2D circle(double radius) {
        return new Ellipse2D.Double(-radius, -radius, 2 * radius, 2 * radius);
    }
}
