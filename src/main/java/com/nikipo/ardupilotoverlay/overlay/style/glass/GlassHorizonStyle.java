package com.nikipo.ardupilotoverlay.overlay.style.glass;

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
import java.awt.Shape;
import java.awt.geom.Arc2D;
import java.awt.geom.Line2D;
import java.util.ArrayList;
import java.util.List;

/** A see-through glass disc with a light sky and a dark ground, so the video stays visible behind the horizon. */
final class GlassHorizonStyle extends AttitudeStyle {

    private static final String ID = "glassHorizon";
    private static final PanelLook PANEL = GlassSurface.disc(26);
    private static final ColorProperty SKY =
            new ColorProperty(key(ID, "sky"), "Sky", "#8ad4ff4d", Section.COLORS);
    private static final ColorProperty GROUND =
            new ColorProperty(key(ID, "ground"), "Ground", "#0a0e1466", Section.COLORS);
    private static final ColorProperty LINES =
            new ColorProperty(key(ID, "lines"), "Horizon and scales", "#ffffffff", Section.COLORS);
    private static final ColorProperty AIRCRAFT =
            new ColorProperty(key(ID, "aircraft"), "Aircraft", "#ffc65cff", Section.COLORS);
    private static final NumberProperty AIRCRAFT_SIZE =
            new NumberProperty(key(ID, "aircraftSize"), "Aircraft size", 190.0, 60, 300, 10, Section.DETAILS);
    private static final NumberProperty PITCH_LINE =
            new NumberProperty(key(ID, "pitchLine"), "Pitch line length", 90.0, 20, 200, 10, Section.DETAILS);

    private static final double RADIUS = 164;

    private final GlassSurface surface = new GlassSurface(ID, PANEL);

    GlassHorizonStyle() {
        super(StyleCategory.GLASS, ID, "Glass horizon", PANEL);
    }

    @Override
    protected List<StyleProperty<?>> styleProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(
                List.of(SKY, GROUND, LINES, AIRCRAFT, AIRCRAFT_SIZE, PITCH_LINE));
        all.addAll(GlassSurface.properties());
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return surface.applies(property, input);
    }

    @Override
    protected void paintBackground(Graphics2D g, StyleInput input, Shape shape) {
        super.paintBackground(g, input, shape);
        surface.paint(g, input, shape);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(2 * RADIUS, 2 * RADIUS);
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        g.translate(RADIUS, RADIUS);
        double unitsPerDegree = 2 * RADIUS / input.get(PITCH_RANGE);
        boolean known = AttitudeReading.attitude(input) != null;
        Color lines = Drawing.faded(input.color(LINES), known ? 1 : 0.4);
        if (known) {
            paintSkyAndGround(g, input, unitsPerDegree, lines);
        }
        paintPitchLines(g, input, unitsPerDegree, input.get(PITCH_LINE) / 2, 0, RADIUS - 62, 20, lines);
        if (input.get(ROLL_SCALE)) {
            // In the band of glass around the horizon, with the pointer inside.
            paintRollScale(g, input, RADIUS + 20, 60, lines, lines);
        }
        paintAircraft(g, input.get(AIRCRAFT_SIZE) / 2, Drawing.faded(input.color(AIRCRAFT), known ? 1 : 0.4),
                input.get(LINE_WIDTH) * 2);
        // Between the pitch lines for 10 and 20 degrees.
        paintMissingValue(g, input, RADIUS * 0.62, input.color(LINES));
    }

    /** Both are cut from the circle along the horizon, which needs no clipping and gives smooth edges. */
    private static void paintSkyAndGround(Graphics2D g, StyleInput input, double unitsPerDegree, Color lines) {
        Graphics2D turned = (Graphics2D) g.create();
        turned.rotate(Math.toRadians(-attitude(input).roll()));
        double y = Math.max(-RADIUS, Math.min(RADIUS, attitude(input).pitch() * unitsPerDegree));
        double angle = Math.toDegrees(Math.asin(y / RADIUS));
        turned.setColor(input.color(SKY));
        turned.fill(segment(-angle, 180 + 2 * angle));
        turned.setColor(input.color(GROUND));
        turned.fill(segment(180 + angle, 180 - 2 * angle));
        double half = Math.sqrt(RADIUS * RADIUS - y * y);
        if (half > 0) {
            Drawing.line(turned, new Line2D.Double(-half, y, half, y), lines, input.get(LINE_WIDTH));
        }
        turned.dispose();
    }

    /** Part of the circle between two points on it, with angles as Java2D counts them. */
    private static Shape segment(double start, double extent) {
        return new Arc2D.Double(-RADIUS, -RADIUS, 2 * RADIUS, 2 * RADIUS, start, extent, Arc2D.CHORD);
    }
}
