package com.nikipo.ardupilotoverlay.overlay.style.launch;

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

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.util.List;

/** A monochrome horizon disc: a slim line with paler ground below it and a small line symbol for the aircraft. */
final class LaunchAttitudeStyle extends AttitudeStyle {

    private static final String ID = "launchAttitude";
    private static final ColorProperty HORIZON =
            new ColorProperty("lineColor", "Lines", LaunchText.WHITE, Section.COLORS);
    private static final ColorProperty GROUND =
            new ColorProperty(key(ID, "ground"), "Ground", "#ffffff2e", Section.COLORS);
    private static final ColorProperty AIRCRAFT =
            new ColorProperty(key(ID, "aircraft"), "Aircraft colour", LaunchText.WHITE, Section.COLORS);
    private static final NumberProperty RING_WIDTH =
            new NumberProperty(key(ID, "ringWidth"), "Ring width", 8.0, 2, 24, 1, Section.DETAILS);
    private static final NumberProperty AIRCRAFT_SIZE =
            new NumberProperty(key(ID, "aircraftSize"), "Aircraft size", 140.0, 60, 280, 10, Section.DETAILS);

    private static final double RADIUS = 170;
    private static final double RING_GAP = 8;
    /** The roll scale ends at this angle on both sides. */
    private static final double ROLL_END = 60;

    LaunchAttitudeStyle(StyleCategory category) {
        super(category, ID, "Launch horizon", PanelLook.disc("#06080b99", 6));
    }

    @Override
    protected List<StyleProperty<?>> styleProperties() {
        return List.of(HORIZON, GROUND, AIRCRAFT, Drawing.TRACK, RING_WIDTH, AIRCRAFT_SIZE);
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return property != RING_WIDTH || input.get(ROLL_SCALE);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(2 * RADIUS, 2 * RADIUS);
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        g.translate(RADIUS, RADIUS);
        boolean known = AttitudeReading.attitude(input) != null;
        double inside = RADIUS - (input.get(ROLL_SCALE) ? input.get(RING_WIDTH) + RING_GAP : 1);
        if (known) {
            paintHorizon(g, input, inside);
        }
        Drawing.line(g, new Ellipse2D.Double(-inside, -inside, 2 * inside, 2 * inside),
                input.color(Drawing.TRACK), 2);
        if (input.get(ROLL_SCALE)) {
            paintRoll(g, input);
        }
        paintSymbol(g, input);
        paintMissingValue(g, input, inside / 2, input.color(HORIZON));
    }

    private static void paintHorizon(Graphics2D g, StyleInput input, double radius) {
        double unitsPerDegree = 2 * radius / input.get(PITCH_RANGE);
        Color lines = input.color(HORIZON);
        Graphics2D sky = (Graphics2D) g.create();
        sky.rotate(Math.toRadians(-attitude(input).roll()));
        double y = Math.max(-radius, Math.min(radius, attitude(input).pitch() * unitsPerDegree));
        // The ground is the part of the disc below the horizon.
        double half = Math.toDegrees(Math.acos(y / radius));
        sky.setColor(input.color(GROUND));
        sky.fill(new Arc2D.Double(-radius, -radius, 2 * radius, 2 * radius, 270 - half, 2 * half, Arc2D.CHORD));
        if (Math.abs(y) < radius) {
            double end = Math.sqrt(radius * radius - y * y);
            Drawing.line(sky, new Line2D.Double(-end, y, end, y), lines, input.get(LINE_WIDTH));
        }
        sky.dispose();
        paintPitchLines(g, input, unitsPerDegree, 30, 0, radius - 34, 19,
                Drawing.faded(lines, 0.65));
    }

    /** The ring fills from the top to where the sky is, and dots mark the usual angles. */
    private static void paintRoll(Graphics2D g, StyleInput input) {
        double width = input.get(RING_WIDTH);
        double radius = RADIUS - width / 2;
        Color lines = input.color(HORIZON);
        Drawing.arc(g, radius, -ROLL_END, 2 * ROLL_END, width, BasicStroke.CAP_BUTT, input.color(Drawing.TRACK));
        for (int mark = -60; mark <= 60; mark += 30) {
            Drawing.tick(g, mark, RADIUS - width - 5, RADIUS, 3, lines);
        }
        double roll = Math.max(-ROLL_END, Math.min(ROLL_END, attitude(input).roll()));
        Drawing.arc(g, radius, 0, -roll, width, BasicStroke.CAP_BUTT, lines);
    }

    /** Seen from behind: a small ring with a wing on each side. */
    private static void paintSymbol(Graphics2D g, StyleInput input) {
        double wing = input.get(AIRCRAFT_SIZE) / 2;
        double body = 9;
        double width = input.get(LINE_WIDTH) + 2;
        Color color = input.color(AIRCRAFT);
        Drawing.line(g, new Ellipse2D.Double(-body, -body, 2 * body, 2 * body), color, width);
        for (int side : new int[]{-1, 1}) {
            // The tips hang down, so the wings stand out from a level horizon.
            Path2D line = new Path2D.Double();
            line.moveTo(side * body, 0);
            line.lineTo(side * wing, 0);
            line.lineTo(side * wing, 10);
            Drawing.line(g, line, color, width);
        }
    }
}
