package com.nikipo.ardupilotoverlay.overlay.style.cockpit;

import com.nikipo.ardupilotoverlay.overlay.style.AttitudeStyle;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ChoiceProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;

/** A round artificial horizon with coloured sky and ground. */
final class HorizonStyle extends AttitudeStyle {

    private static final ChoiceProperty SHAPE =
            new ChoiceProperty("shape", "Shape", "Round", List.of("Round", "Square"), Section.DETAILS);

    private static final double RADIUS = 200;

    HorizonStyle(StyleCategory category) {
        super(category, "horizon", "Horizon", PanelLook.disc("#0b121bcc", 10).withBorder(0, "#ffffffd0"));
    }

    @Override
    protected List<StyleProperty<?>> styleProperties() {
        return List.of(SHAPE, CockpitSky.SKY, CockpitSky.GROUND, CockpitSky.LINES, CockpitSky.AIRCRAFT);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(2 * RADIUS, 2 * RADIUS);
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        g.translate(RADIUS, RADIUS);
        double unitsPerDegree = 2 * RADIUS / input.get(PITCH_RANGE);
        Shape face = outline(input, -RADIUS, 2 * RADIUS);
        CockpitSky.paint(g, input, face, horizon(attitude(input), unitsPerDegree), 1.6 * RADIUS);

        Color lines = input.color(CockpitSky.LINES);
        Graphics2D inside = (Graphics2D) g.create();
        inside.clip(face);
        paintPitchLines(inside, input, unitsPerDegree, 48, 0,
                input.get(ROLL_SCALE) ? RADIUS - 74 : RADIUS, 20, lines);
        inside.dispose();
        if (input.get(ROLL_SCALE)) {
            paintRollScale(g, input, RADIUS - 12, 60, lines, lines);
        }
        paintAircraft(g, 130, input.color(CockpitSky.AIRCRAFT), input.get(LINE_WIDTH) * 2);
        paintMissingValue(g, input, 0.65 * RADIUS, lines);
    }

    @Override
    protected Shape panelShape(StyleInput input, double width, double height) {
        // Half a border away from the edge.
        double edge = super.panelShape(input, width, height).getBounds2D().getX();
        return outline(input, edge, width - 2 * edge);
    }

    private static Shape outline(StyleInput input, double start, double length) {
        return input.get(SHAPE).equals("Round") ? new Ellipse2D.Double(start, start, length, length)
                : new RoundRectangle2D.Double(start, start, length, length, 56, 56);
    }
}
