package com.nikipo.ardupilotoverlay.overlay.style.arc;

import com.nikipo.ardupilotoverlay.overlay.style.AttitudeReading;
import com.nikipo.ardupilotoverlay.overlay.style.AttitudeStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.widget.Attitude;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Line2D;
import java.util.List;

/** A horizon line and pitch lines between two side arcs, on which dots show the roll angle. */
final class ArcHorizonStyle extends AttitudeStyle {

    private static final String ID = "arcHorizon";
    private static final ColorProperty LINES =
            new ColorProperty(key(ID, "lines"), "Horizon and pitch lines", "#ffffffff", Section.COLORS);
    private static final ColorProperty AIRCRAFT =
            new ColorProperty(key(ID, "aircraft"), "Aircraft", "#22d3eeff", Section.COLORS);
    private static final NumberProperty THICKNESS =
            new NumberProperty(key(ID, "thickness"), "Arc width", 10.0, 2, 30, 1, Section.DETAILS);
    private static final NumberProperty LENGTH =
            new NumberProperty(key(ID, "length"), "Arc length (°)", 100.0, 40, 120, 10, Section.DETAILS);

    private static final double RADIUS = 220;
    private static final double HALF_HEIGHT = 190;
    private static final double AIRCRAFT_SIZE = 56;

    ArcHorizonStyle(StyleCategory category) {
        super(category, ID, "Arc horizon", PanelLook.none());
    }

    @Override
    protected List<StyleProperty<?>> styleProperties() {
        return List.of(ArcDrawing.ACCENT, ArcDrawing.TRACK, LINES, AIRCRAFT, THICKNESS, LENGTH, ArcDrawing.SHADING);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(2 * RADIUS, 2 * HALF_HEIGHT);
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        g.translate(RADIUS, HALF_HEIGHT);
        double thickness = input.get(THICKNESS);
        double radius = RADIUS - thickness / 2 - 4;
        boolean known = AttitudeReading.attitude(input) != null;
        double roll = attitude(input).roll();
        for (int side : new int[]{-1, 1}) {
            paintSideArc(g, input, radius, side * 90, known, roll);
        }
        double inner = radius - thickness / 2 - 20;
        if (known) {
            double unitsPerDegree = 2 * HALF_HEIGHT / input.get(PITCH_RANGE);
            paintHorizonLine(g, input, inner, unitsPerDegree);
            paintPitchLines(g, input, unitsPerDegree, 72, 40, HALF_HEIGHT - 30, 20, input.color(LINES));
        }
        paintAircraft(g, AIRCRAFT_SIZE, input.color(AIRCRAFT), input.get(LINE_WIDTH) * 1.6);
        paintMissingValue(g, input, 70, input.color(LINES));
    }

    private static void paintSideArc(Graphics2D g, StyleInput input, double radius, double middle, boolean known,
                                     double roll) {
        double length = input.get(LENGTH);
        double thickness = input.get(THICKNESS);
        ArcDrawing.track(g, input, radius, middle - length / 2, length, thickness);
        if (input.get(ROLL_SCALE)) {
            for (int mark = -60; mark <= 60; mark += 15) {
                if (Math.abs(mark) <= length / 2) {
                    double start = radius - thickness / 2 - 4;
                    Drawing.tick(g, middle + mark, start, start - (mark % 30 == 0 ? 12 : 7), 2.5, input.color(LINES));
                }
            }
        }
        if (known) {
            // The horizon turns against the roll. Beyond the end of the arc the fill stays full.
            double end = Math.max(0, Math.min(1, 0.5 - roll / length));
            ArcDrawing.fill(g, input, radius, middle - length / 2, length, thickness, 0.5, end,
                    input.color(ArcDrawing.ACCENT));
            ArcDrawing.dot(g, radius, middle - length / 2 + length * end, thickness + 8, input.color(LINES));
        }
    }

    /** From arc to arc, with a gap for the aircraft. It waits at the edge when the pitch is out of view. */
    private static void paintHorizonLine(Graphics2D g, StyleInput input, double radius, double unitsPerDegree) {
        Attitude attitude = attitude(input);
        double limit = HALF_HEIGHT - 20;
        double shift = Math.max(-limit, Math.min(limit, attitude.pitch() * unitsPerDegree));
        double end = Math.sqrt(radius * radius - shift * shift);
        AffineTransform turn = AffineTransform.getRotateInstance(Math.toRadians(-attitude.roll()));
        for (int side : new int[]{-1, 1}) {
            Drawing.line(g, turn.createTransformedShape(new Line2D.Double(side * 74, shift, side * end, shift)),
                    input.color(LINES), input.get(LINE_WIDTH) * 1.6);
        }
    }
}
