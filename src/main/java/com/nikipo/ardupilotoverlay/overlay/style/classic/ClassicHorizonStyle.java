package com.nikipo.ardupilotoverlay.overlay.style.classic;

import com.nikipo.ardupilotoverlay.overlay.style.AttitudeReading;
import com.nikipo.ardupilotoverlay.overlay.style.AttitudeStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.NumberReading;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.widget.Attitude;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Line2D;
import java.util.List;

/** A large open horizon: a bank scale above and a shaded half circle for the ground, with the angles in windows. */
final class ClassicHorizonStyle extends AttitudeStyle {

    private static final String ID = "classicHorizon";
    private static final ColorProperty SHADE =
            new ColorProperty(key(ID, "shade"), "Ground shade", "#15171b99", Section.COLORS);
    private static final ColorProperty LINES =
            new ColorProperty("lineColor", "Lines", ClassicInk.WHITE, Section.COLORS);
    private static final ColorProperty AIRCRAFT =
            new ColorProperty("aircraftColor", "Aircraft and pointer", ClassicInk.ORANGE, Section.COLORS);
    private static final ColorProperty WINDOW =
            new ColorProperty(key(ID, "window"), "Number windows", ClassicInk.FACE, Section.COLORS);
    private static final FlagProperty NUMBERS =
            new FlagProperty(key(ID, "numbers"), "Show roll and pitch", true, Section.CONTENT);

    private static final double RADIUS = 220;
    private static final double GROUND = 178;
    private static final double WIDTH = 460;
    private static final double TOP = 6;
    private static final double HEIGHT = 470;
    private static final double WINDOW_WIDTH = 142;

    ClassicHorizonStyle(StyleCategory category) {
        super(category, ID, "Open horizon", PanelLook.disc(ClassicInk.FACE, 20).hidden());
    }

    @Override
    protected List<StyleProperty<?>> styleProperties() {
        return List.of(NUMBERS, SHADE, LINES, AIRCRAFT, WINDOW, ClassicParts.FONT);
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return property != WINDOW && property != ClassicParts.FONT || input.get(NUMBERS);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(WIDTH, HEIGHT);
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        g.translate(WIDTH / 2, RADIUS + TOP);
        Color lines = input.color(LINES);
        Color aircraft = input.color(AIRCRAFT);
        boolean known = AttitudeReading.attitude(input) != null;
        if (known) {
            paintGround(g, input, lines);
        }
        if (input.get(ROLL_SCALE)) {
            Drawing.arc(g, RADIUS, -60, 120, input.get(LINE_WIDTH), BasicStroke.CAP_BUTT, lines);
            paintRollScale(g, input, RADIUS, 60, lines, known ? aircraft : Drawing.faded(aircraft, 0));
        }
        paintAircraft(g, 92, known ? aircraft : Drawing.faded(aircraft, 0.4), input.get(LINE_WIDTH) * 2);
        if (input.get(NUMBERS)) {
            Attitude attitude = AttitudeReading.attitude(input);
            paintWindow(g, input, -1, "ROLL", known ? attitude.roll() : Double.NaN);
            paintWindow(g, input, 1, "PITCH", known ? attitude.pitch() : Double.NaN);
        }
    }

    private static void paintGround(Graphics2D g, StyleInput input, Color lines) {
        Attitude attitude = attitude(input);
        double unitsPerDegree = 2 * GROUND / input.get(PITCH_RANGE);
        double horizon = attitude.pitch() * unitsPerDegree;
        Graphics2D turned = (Graphics2D) g.create();
        turned.rotate(Math.toRadians(-attitude.roll()));
        turned.setColor(input.color(SHADE));
        turned.fill(ClassicParts.circleBelow(GROUND, horizon));
        if (Math.abs(horizon) < GROUND) {
            double half = Math.sqrt(GROUND * GROUND - horizon * horizon);
            Drawing.line(turned, new Line2D.Double(-half, horizon, half, horizon), lines, input.get(LINE_WIDTH));
        }
        turned.dispose();
        paintPitchLines(g, input, unitsPerDegree, 46, 0, GROUND - 40, 20, lines);
    }

    private static void paintWindow(Graphics2D g, StyleInput input, int side, String name, double angle) {
        double x = side * (WINDOW_WIDTH / 2 + 4);
        double y = HEIGHT - RADIUS - TOP - 24;
        ClassicParts.window(g, x, y, WINDOW_WIDTH, 44, input.color(WINDOW));
        Lettering small = Lettering.of(input.get(ClassicParts.FONT), 20).spaced(0.05);
        small.draw(g, name, x - WINDOW_WIDTH / 2 + 14, y + small.capitalHeight() / 2, input.color(LINES));
        String text = NumberReading.format(angle, 0) + (Double.isFinite(angle) ? "°" : "");
        Lettering font = ClassicParts.fitted(input, 32, text, 72);
        font.draw(g, text, x + WINDOW_WIDTH / 2 - 14 - font.width(text), y + font.capitalHeight() / 2,
                input.color(LINES));
    }
}
