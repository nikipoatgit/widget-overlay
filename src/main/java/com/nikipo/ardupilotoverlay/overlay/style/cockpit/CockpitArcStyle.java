package com.nikipo.ardupilotoverlay.overlay.style.cockpit;

import com.nikipo.ardupilotoverlay.overlay.style.Compass;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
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
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;

/** The upper part of a large compass card, as on navigation displays, with the heading in a box above it. */
final class CockpitArcStyle extends CockpitStyle {

    private static final String ID = "cockpitArc";
    private static final NumberProperty RADIUS =
            new NumberProperty(key(ID, "radius"), "Radius", 300.0, 150, 800, 10, Section.LAYOUT);
    private static final NumberProperty ANGLE =
            new NumberProperty(key(ID, "angle"), "Visible angle (°)", 100.0, 40, 160, 10, Section.SCALE);
    private static final NumberProperty BAND =
            new NumberProperty(key(ID, "band"), "Band height", 58.0, 46, 90, 2, Section.LAYOUT);
    private static final ColorProperty BOX =
            new ColorProperty(key(ID, "box"), "Value box", "#05090fe6", Section.COLORS);
    private static final ColorProperty NORTH =
            new ColorProperty(key(ID, "north"), "North", "#f2a07cff", Section.COLORS);
    private static final NumberProperty VALUE_SIZE =
            new NumberProperty(key(ID, "valueSize"), "Value size", 34.0, 18, 40, 2, Section.TEXT);
    private static final NumberProperty LETTER_SIZE =
            new NumberProperty(key(ID, "letterSize"), "Letter size", 26.0, 14, 32, 1, Section.TEXT);

    private static final double BOX_WIDTH = 116;
    private static final double BOX_HEIGHT = 48;
    /** Between the value box and the arc. */
    private static final double GAP = 4;

    CockpitArcStyle(StyleCategory category, Subject subject) {
        // Its own shape has no corners to round, like a disc.
        super(category, ID, "Heading arc", PanelLook.disc(GLASS, 0), subject);
    }

    @Override
    boolean hasLabel() {
        return false;
    }

    @Override
    protected boolean canFlip() {
        return false;
    }

    @Override
    List<StyleProperty<?>> instrumentProperties() {
        return List.of(RADIUS, ANGLE, BAND, ACCENT, NORTH, BOX, VALUE_SIZE, LETTER_SIZE);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        double half = Math.toRadians(input.get(ANGLE) / 2);
        double radius = input.get(RADIUS);
        double lowest = radius - (radius - input.get(BAND)) * Math.cos(half);
        return new Size(2 * radius * Math.sin(Math.min(half, Math.PI / 2)), BOX_HEIGHT + GAP + lowest);
    }

    @Override
    protected Shape panelShape(StyleInput input, double width, double height) {
        Size content = contentSize(input);
        double inset = (width - content.width()) / 2;
        // The usual outline tells how far the border reaches inwards.
        double grow = inset - super.panelShape(input, width, height).getBounds2D().getX();
        double radius = input.get(RADIUS);
        return ring(input, width / 2, inset + BOX_HEIGHT + GAP + radius, grow);
    }

    private static Shape ring(StyleInput input, double x, double y, double grow) {
        double outer = input.get(RADIUS) + grow;
        double inner = Math.max(1, input.get(RADIUS) - input.get(BAND) - grow);
        double angle = input.get(ANGLE);
        Path2D ring = new Path2D.Double();
        ring.append(new Arc2D.Double(x - outer, y - outer, 2 * outer, 2 * outer,
                90 + angle / 2, -angle, Arc2D.OPEN), false);
        ring.append(new Arc2D.Double(x - inner, y - inner, 2 * inner, 2 * inner,
                90 - angle / 2, angle, Arc2D.OPEN), true);
        ring.closePath();
        return ring;
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        double radius = input.get(RADIUS);
        g.translate(contentSize(input).width() / 2, 0);
        g.setColor(input.color(BOX));
        g.fill(new RoundRectangle2D.Double(-BOX_WIDTH / 2, 0, BOX_WIDTH, BOX_HEIGHT, 16, 16));
        valueLettering(input, input.get(VALUE_SIZE), BOX_WIDTH - 40).drawCentered(g,
                reading.text(input) + reading.unit(input), 0, BOX_HEIGHT / 2, input.color(TEXT));
        g.translate(0, BOX_HEIGHT + GAP + radius);
        double value = reading.value(input);
        if (Double.isFinite(value)) {
            paintCard(g, input, value, radius);
            Drawing.pointer(g, 0, -radius + 14, 15, 180, input.color(ACCENT));
        }
    }

    private void paintCard(Graphics2D g, StyleInput input, double heading, double radius) {
        double half = input.get(ANGLE) / 2;
        for (int degrees = (int) Math.ceil((heading - half) / 5) * 5; degrees <= heading + half; degrees += 5) {
            double angle = degrees - heading;
            boolean main = degrees % 10 == 0;
            double strength = Math.min(1, Math.max(0, (half - 4 - Math.abs(angle)) / (0.14 * half)));
            Drawing.tick(g, angle, radius - 4, radius - (main ? 18 : 11), main ? 3 : 2,
                    Drawing.faded(input.color(LABEL_COLOR), strength));
            boolean direction = degrees % 45 == 0;
            if (degrees % 30 == 0 || direction) {
                Color color = input.color(Math.floorMod(degrees, 360) == 0 ? NORTH : direction ? TEXT : LABEL_COLOR);
                String text = direction ? Compass.name(degrees) : String.valueOf(Math.floorMod(degrees, 360) / 10);
                Graphics2D turned = (Graphics2D) g.create();
                turned.rotate(Math.toRadians(angle));
                lettering(input, input.get(LETTER_SIZE)).drawCentered(turned, text, 0,
                        -radius + (18 + input.get(BAND)) / 2 + 1, Drawing.faded(color, strength));
                turned.dispose();
            }
        }
    }
}
