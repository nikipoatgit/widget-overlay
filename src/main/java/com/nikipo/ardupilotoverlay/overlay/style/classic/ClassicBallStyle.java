package com.nikipo.ardupilotoverlay.overlay.style.classic;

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

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Line2D;
import java.util.List;

/** A round artificial horizon: a muted ball behind a matte ring with bank marks. */
final class ClassicBallStyle extends AttitudeStyle {

    private static final String ID = "classicBall";
    private static final ColorProperty SKY = new ColorProperty("sky", "Sky", "#4f8fb8ff", Section.COLORS);
    private static final ColorProperty GROUND = new ColorProperty("ground", "Ground", "#7c5a3cff", Section.COLORS);
    private static final ColorProperty LINES =
            new ColorProperty("lineColor", "Lines", ClassicInk.WHITE, Section.COLORS);
    private static final ColorProperty AIRCRAFT =
            new ColorProperty("aircraftColor", "Aircraft and pointer", ClassicInk.ORANGE, Section.COLORS);
    private static final double RADIUS = 178;
    private static final NumberProperty RING =
            new NumberProperty(key(ID, "ring"), "Ring width", 26.0, 0, 60, 2, Section.LAYOUT);

    ClassicBallStyle(StyleCategory category) {
        super(category, ID, "Horizon ball", PanelLook.disc(ClassicInk.FACE, 8));
    }

    @Override
    protected List<StyleProperty<?>> styleProperties() {
        return List.of(RING, SKY, GROUND, LINES, AIRCRAFT);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(2 * RADIUS, 2 * RADIUS);
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        g.translate(RADIUS, RADIUS);
        double ball = RADIUS - input.get(RING);
        Color lines = input.color(LINES);
        boolean known = AttitudeReading.attitude(input) != null;
        if (known) {
            paintBall(g, input, ball, lines);
        }
        if (input.get(ROLL_SCALE)) {
            paintRollScale(g, input, RADIUS, 60, lines, known ? input.color(AIRCRAFT) : Drawing.faded(lines, 0));
        }
        paintAircraft(g, ball * 0.62, known ? input.color(AIRCRAFT) : Drawing.faded(input.color(AIRCRAFT), 0.4),
                input.get(LINE_WIDTH) * 2);
        paintMissingValue(g, input, ball / 2, lines);
    }

    private static void paintBall(Graphics2D g, StyleInput input, double ball, Color lines) {
        Attitude attitude = attitude(input);
        double unitsPerDegree = 2 * ball / input.get(PITCH_RANGE);
        double horizon = attitude.pitch() * unitsPerDegree;
        Graphics2D turned = (Graphics2D) g.create();
        turned.rotate(Math.toRadians(-attitude.roll()));
        turned.setColor(input.color(GROUND));
        turned.fill(ClassicParts.circleBelow(ball, horizon));
        turned.setColor(input.color(SKY));
        // The sky is the same shape, seen upside down.
        turned.rotate(Math.PI);
        turned.fill(ClassicParts.circleBelow(ball, -horizon));
        turned.rotate(-Math.PI);
        if (Math.abs(horizon) < ball) {
            double half = Math.sqrt(ball * ball - horizon * horizon) - 1;
            Drawing.line(turned, new Line2D.Double(-half, horizon, half, horizon), lines, input.get(LINE_WIDTH));
        }
        turned.dispose();
        paintPitchLines(g, input, unitsPerDegree, 42, 0, ball - (input.get(ROLL_SCALE) ? 56 : 36), 20, lines);
    }
}
