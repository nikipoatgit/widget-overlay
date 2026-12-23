package com.nikipo.ardupilotoverlay.overlay.style.arc;

import com.nikipo.ardupilotoverlay.overlay.style.AttitudeReading;
import com.nikipo.ardupilotoverlay.overlay.style.BaseStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.widget.Attitude;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.List;

/** The aircraft seen from behind, leaning under an arc for roll, with a short arc at its side for pitch. */
final class ArcLeanStyle extends BaseStyle {

    private static final String ID = "arcLean";
    private static final NumberProperty THICKNESS =
            new NumberProperty(key(ID, "thickness"), "Arc width", 10.0, 2, 24, 1, Section.DETAILS);
    private static final NumberProperty ROLL_RANGE =
            new NumberProperty(key(ID, "rollRange"), "Roll up to (°)", 60.0, 10, 180, 5, Section.SCALE);
    private static final NumberProperty PITCH_RANGE =
            new NumberProperty(key(ID, "pitchRange"), "Pitch up to (°)", 30.0, 5, 90, 5, Section.SCALE);
    private static final ColorProperty AIRCRAFT =
            new ColorProperty(key(ID, "aircraft"), "Aircraft", "#ffffffff", Section.COLORS);

    private static final double RADIUS = 124;
    private static final double SIDE = 8;
    private static final double BELOW = 128;
    private static final double ROLL_SWEEP = 116;
    private static final double PITCH_SWEEP = 44;
    /** Of the pitch arc, counted from the top. */
    private static final double PITCH_MIDDLE = 92;

    private final ArcText text = new ArcText(ID, new AttitudeReading(), 42);

    ArcLeanStyle(StyleCategory category) {
        super(category, ID, "Roll and pitch arcs", PanelLook.none());
    }

    @Override
    protected boolean canFlip() {
        return false;
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(text.properties());
        all.addAll(List.of(ArcDrawing.ACCENT, ArcDrawing.TRACK, ArcDrawing.TIP_COLOR, AIRCRAFT, THICKNESS,
                ROLL_RANGE, PITCH_RANGE, ArcDrawing.SHADING, ArcDrawing.TIP));
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return property == ArcDrawing.TIP_COLOR ? input.get(ArcDrawing.TIP) : text.applies(property, input, false);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(2 * (RADIUS + SIDE), RADIUS + BELOW);
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        g.translate(RADIUS + SIDE, RADIUS);
        Attitude attitude = AttitudeReading.attitude(input);
        boolean known = attitude != null;
        paintArc(g, input, -ROLL_SWEEP / 2, ROLL_SWEEP, known ? attitude.roll() / input.get(ROLL_RANGE) : Double.NaN);
        paintArc(g, input, PITCH_MIDDLE + PITCH_SWEEP / 2, -PITCH_SWEEP,
                known ? attitude.pitch() / input.get(PITCH_RANGE) : Double.NaN);

        Color color = input.color(AIRCRAFT);
        paintAircraft(g, known ? attitude.roll() : 0, known ? color : Drawing.faded(color, 0.45));
        text.paintValue(g, input, 0, 84, ArcText.MIDDLE, 2 * RADIUS - 44);
        text.paintLabel(g, input, 0, 119, ArcText.MIDDLE, 2 * RADIUS);
    }

    /** @param part from -1 to 1, filled from the middle of the arc */
    private static void paintArc(Graphics2D g, StyleInput input, double from, double sweep, double part) {
        double thickness = input.get(THICKNESS);
        double radius = RADIUS - thickness / 2;
        ArcDrawing.track(g, input, radius, from, sweep, thickness);
        Drawing.tick(g, from + sweep / 2, radius - thickness / 2 - 5, radius - thickness / 2 - 15, 3,
                input.color(ArcDrawing.TEXT));
        if (Double.isFinite(part)) {
            double fraction = Drawing.fraction(part, -1, 1);
            ArcDrawing.fill(g, input, radius, from, sweep, thickness, 0.5, fraction, input.color(ArcDrawing.ACCENT));
            ArcDrawing.tip(g, input, radius, from + sweep * fraction, thickness);
        }
    }

    private static void paintAircraft(Graphics2D g, double roll, Color color) {
        Path2D shape = new Path2D.Double();
        for (int side : new int[]{-1, 1}) {
            shape.moveTo(0, -4);
            shape.lineTo(side * 66, -5);
            shape.lineTo(side * 66, -1);
            shape.lineTo(0, 6);
            shape.closePath();
        }
        shape.moveTo(-3, 0);
        shape.lineTo(-1.5, -34);
        shape.lineTo(1.5, -34);
        shape.lineTo(3, 0);
        shape.closePath();
        Graphics2D leaning = (Graphics2D) g.create();
        leaning.rotate(Math.toRadians(roll));
        leaning.setColor(color);
        // Joined first, so that the parts do not show in a see-through colour.
        Area aircraft = new Area(new Ellipse2D.Double(-10, -10, 20, 20));
        aircraft.add(new Area(shape));
        leaning.fill(aircraft);
        leaning.dispose();
    }
}
