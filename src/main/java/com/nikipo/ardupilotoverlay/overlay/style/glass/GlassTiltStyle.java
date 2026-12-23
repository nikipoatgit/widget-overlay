package com.nikipo.ardupilotoverlay.overlay.style.glass;

import com.nikipo.ardupilotoverlay.overlay.style.AttitudeReading;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.NumberReading;
import com.nikipo.ardupilotoverlay.overlay.widget.Attitude;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

/** Two small dials: the aircraft from behind for roll and from the side for pitch, each with its angle. */
final class GlassTiltStyle extends GlassStyle {

    private static final String ID = "glassTilt";
    private static final FlagProperty NUMBERS =
            new FlagProperty(key(ID, "numbers"), "Show angles", true, Section.CONTENT);
    private static final FlagProperty LABELS =
            new FlagProperty(key(ID, "labels"), "Show names", true, Section.CONTENT);
    private static final NumberProperty RING =
            new NumberProperty(key(ID, "ring"), "Ring width", 6.0, 2, 20, 1, Section.DETAILS);
    private static final NumberProperty AIRCRAFT =
            new NumberProperty(key(ID, "aircraft"), "Aircraft size (%)", 100.0, 40, 130, 5, Section.DETAILS);
    private static final NumberProperty NUMBER_SIZE =
            new NumberProperty(key(ID, "numberSize"), "Angle size", 34.0, 16, 60, 2, Section.TEXT);

    private static final Shape FROM_BEHIND = fromBehind();
    private static final Shape FROM_THE_SIDE = fromTheSide();
    private static final double RADIUS = 72;
    private static final double GAP = 32;
    private static final double ROW = 52;
    private static final double LABEL_ROW = 26;

    GlassTiltStyle() {
        super(ID, "Roll and pitch dials", GlassSurface.box(36, 26));
    }

    @Override
    protected boolean canFlip() {
        return false;
    }

    @Override
    List<StyleProperty<?>> ownProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(List.of(NUMBERS, LABELS, Drawing.TEXT, LABEL_COLOR, ACCENT, TRACK,
                NUMBER_SIZE, RING, AIRCRAFT));
        all.addAll(AttitudeReading.adjustments());
        return all;
    }

    @Override
    boolean ownApplies(StyleProperty<?> property, StyleInput input) {
        return property != LABEL_COLOR || input.get(LABELS);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(4 * RADIUS + GAP,
                2 * RADIUS + (input.get(NUMBERS) ? ROW : 0) + (input.get(LABELS) ? LABEL_ROW : 0));
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        Attitude attitude = AttitudeReading.attitude(input);
        double roll = attitude == null ? Double.NaN : attitude.roll();
        double pitch = attitude == null ? Double.NaN : attitude.pitch();
        g.translate(RADIUS, RADIUS);
        // Seen from behind, a roll to the right turns with the clock. The nose points right, so it rises against it.
        paintDial(g, input, "ROLL", roll, roll, FROM_BEHIND);
        g.translate(2 * RADIUS + GAP, 0);
        paintDial(g, input, "PITCH", pitch, -pitch, FROM_THE_SIDE);
    }

    private void paintDial(Graphics2D g, StyleInput input, String name, double angle, double turn, Shape aircraft) {
        boolean known = Double.isFinite(angle);
        double ring = input.get(RING);
        double radius = RADIUS - ring / 2;
        Drawing.arc(g, radius, 0, 360, ring, BasicStroke.CAP_BUTT, input.color(TRACK));
        if (known) {
            Drawing.arc(g, radius, 90, turn, ring, BasicStroke.CAP_ROUND, input.color(ACCENT));
            Drawing.arc(g, radius, 270, turn, ring, BasicStroke.CAP_ROUND, input.color(ACCENT));
        }
        Graphics2D turned = (Graphics2D) g.create();
        turned.rotate(known ? Math.toRadians(turn) : 0);
        double size = input.get(AIRCRAFT) / 100;
        turned.scale(size, size);
        turned.setColor(known ? input.color(Drawing.TEXT) : input.color(TRACK));
        turned.fill(aircraft);
        turned.dispose();

        double y = RADIUS;
        if (input.get(NUMBERS)) {
            Lettering font = lettering(input, input.get(NUMBER_SIZE));
            // Centred without the degree sign, which would push the number to the left.
            String text = NumberReading.format(angle, 0);
            font.drawCentered(g, text, 0, y + ROW / 2 + 4, input.color(Drawing.TEXT));
            if (known) {
                font.draw(g, "°", font.width(text) / 2, y + ROW / 2 + 4 + font.capitalHeight() / 2,
                        input.color(Drawing.TEXT));
            }
            y += ROW;
        }
        if (input.get(LABELS)) {
            Lettering.label(18).drawCentered(g, name, 0, y + LABEL_ROW - 6, input.color(LABEL_COLOR));
        }
    }

    private static Area fromBehind() {
        Area shape = new Area(new Ellipse2D.Double(-9, -9, 18, 18));
        shape.add(new Area(new RoundRectangle2D.Double(-54, -3, 108, 6, 6, 6)));
        shape.add(new Area(new RoundRectangle2D.Double(-2.5, -28, 5, 24, 5, 5)));
        shape.add(new Area(new RoundRectangle2D.Double(-19, -29, 38, 5, 5, 5)));
        return shape;
    }

    private static Path2D fromTheSide() {
        Path2D shape = new Path2D.Double();
        // Fuselage from the nose along the top to the tail, then back along the belly.
        shape.moveTo(52, 2);
        shape.curveTo(46, -7, 32, -9, 20, -10);
        shape.curveTo(12, -17, -2, -17, -10, -9);
        shape.lineTo(-38, -5);
        shape.lineTo(-48, -25);
        shape.lineTo(-56, -25);
        shape.lineTo(-52, 0);
        shape.curveTo(-30, 8, 0, 11, 24, 10);
        shape.curveTo(38, 10, 48, 8, 52, 2);
        shape.closePath();
        return shape;
    }
}
