package com.nikipo.ardupilotoverlay.overlay.style.cockpit;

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
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ChoiceProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;

/** The attitude part of a primary flight display: a wide horizon with bank arc, side marks and exact angles. */
final class CockpitDisplayStyle extends AttitudeStyle {

    private static final String ID = "cockpitDisplay";
    private static final NumberProperty WIDTH =
            new NumberProperty(key(ID, "width"), "Width", 500.0, 360, 1000, 20, Section.LAYOUT);
    private static final NumberProperty HEIGHT =
            new NumberProperty(key(ID, "height"), "Height", 400.0, 320, 1000, 20, Section.LAYOUT);
    private static final NumberProperty ROUNDING =
            new NumberProperty(key(ID, "rounding"), "Rounded picture", 24.0, 0, 100, 2, Section.DETAILS);
    private static final FlagProperty SIDE_MARKS =
            new FlagProperty(key(ID, "sideMarks"), "Side marks", true, Section.DETAILS);
    private static final FlagProperty ANGLES =
            new FlagProperty(key(ID, "angles"), "Exact angles", true, Section.CONTENT);
    private static final ColorProperty BOX =
            new ColorProperty(key(ID, "box"), "Angle boxes", "#05090fb3", Section.COLORS);
    private static final ChoiceProperty FONT = CockpitStyle.font(ID);

    private static final double ROLL_TOP = 26;

    CockpitDisplayStyle(StyleCategory category) {
        super(category, ID, "Flight display", PanelLook.box("#0b121bcc", 32, 10).hidden());
    }

    @Override
    protected List<StyleProperty<?>> styleProperties() {
        return List.of(WIDTH, HEIGHT, ANGLES, CockpitSky.SKY, CockpitSky.GROUND, CockpitSky.LINES,
                CockpitSky.AIRCRAFT, BOX, FONT, ROUNDING, SIDE_MARKS);
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return property != BOX && property != FONT || input.get(ANGLES);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(input.get(WIDTH), input.get(HEIGHT));
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        double halfWidth = input.get(WIDTH) / 2;
        double halfHeight = input.get(HEIGHT) / 2;
        double corner = 2 * input.get(ROUNDING);
        g.translate(halfWidth, halfHeight);
        Shape face = new RoundRectangle2D.Double(-halfWidth, -halfHeight, 2 * halfWidth, 2 * halfHeight,
                corner, corner);
        double unitsPerDegree = 2 * halfHeight / input.get(PITCH_RANGE);
        CockpitSky.paint(g, input, face, horizon(attitude(input), unitsPerDegree), 1.6 * halfHeight);

        Color lines = input.color(CockpitSky.LINES);
        double radius = halfHeight - ROLL_TOP;
        double free = input.get(ROLL_SCALE) ? radius - 40 : halfHeight - 16;
        paintPitchLines(g, input, unitsPerDegree, 60, 0, free, 20, lines);
        if (input.get(ROLL_SCALE)) {
            Drawing.arc(g, radius, -60, 120, input.get(LINE_WIDTH) * 0.7, BasicStroke.CAP_BUTT, lines);
            paintRollScale(g, input, radius, 60, lines, input.color(CockpitSky.AIRCRAFT));
        }
        Color aircraft = input.color(CockpitSky.AIRCRAFT);
        if (input.get(SIDE_MARKS)) {
            for (int side : new int[]{-1, 1}) {
                Drawing.pointer(g, side * (halfWidth - 32), 0, 20, side * -90, aircraft);
            }
        }
        paintWings(g, aircraft, input.get(LINE_WIDTH));
        if (input.get(ANGLES)) {
            paintAngles(g, input, halfWidth, halfHeight);
        } else {
            paintMissingValue(g, input, halfHeight / 2, lines);
        }
    }

    /** Two solid bent wings and a square nose. */
    private static void paintWings(Graphics2D g, Color color, double lineWidth) {
        double t = lineWidth * 1.3;
        g.setColor(color);
        for (int side : new int[]{-1, 1}) {
            g.fill(CockpitStyle.polygon(side * 160, -t, side * 92, -t, side * 92, 24, side * (92 + 2 * t), 24,
                    side * (92 + 2 * t), t, side * 160, t));
        }
        g.fill(new Rectangle2D.Double(-1.3 * t, -1.3 * t, 2.6 * t, 2.6 * t));
    }

    private static void paintAngles(Graphics2D g, StyleInput input, double halfWidth, double halfHeight) {
        Attitude attitude = AttitudeReading.attitude(input);
        for (int side : new int[]{-1, 1}) {
            double angle = attitude == null ? Double.NaN : side < 0 ? attitude.roll() : attitude.pitch();
            double middle = side * (halfWidth - 78);
            double y = halfHeight - 34;
            g.setColor(input.color(BOX));
            g.fill(new RoundRectangle2D.Double(middle - 64, y - 20, 128, 40, 12, 12));
            String text = NumberReading.format(angle, 0) + (attitude == null ? "" : "°");
            Lettering label = Lettering.label(17);
            label.draw(g, side < 0 ? "ROLL" : "PITCH", middle - 54, y + label.capitalHeight() / 2,
                    input.color(CockpitSky.LINES));
            Lettering font = Lettering.of(input.get(FONT), 23);
            CockpitStyle.drawRight(g, font, text, middle + 56, y + font.capitalHeight() / 2,
                    input.color(CockpitSky.LINES));
        }
    }
}
