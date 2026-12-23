package com.nikipo.ardupilotoverlay.overlay.style.launch;

import com.nikipo.ardupilotoverlay.overlay.style.AttitudeReading;
import com.nikipo.ardupilotoverlay.overlay.style.BaseStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.Reading;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.List;

/** Two discs that show the aircraft from outside: from behind for the roll and from the side for the pitch. */
final class LaunchTiltStyle extends BaseStyle {

    private static final String ID = "launchTilt";
    private static final ColorProperty AIRCRAFT =
            new ColorProperty(key(ID, "aircraft"), "Aircraft colour", LaunchText.WHITE, Section.COLORS);
    private static final ColorProperty ACCENT = Drawing.accent(LaunchText.WHITE);
    private static final NumberProperty AIRCRAFT_LINE =
            new NumberProperty(key(ID, "aircraftLine"), "Aircraft line width", 5.0, 2, 12, 1, Section.DETAILS);
    private static final NumberProperty RING_WIDTH =
            new NumberProperty(key(ID, "ringWidth"), "Ring width", 8.0, 2, 24, 1, Section.DETAILS);
    private static final FlagProperty LEVEL_LINE =
            new FlagProperty(key(ID, "levelLine"), "Level line", true, Section.DETAILS);
    private static final NumberProperty DISTANCE =
            new NumberProperty(key(ID, "distance"), "Space between", 34.0, 0, 1200, 10, Section.LAYOUT);

    private static final double RADIUS = 108;
    /** Small enough to clear the texts at every angle. */
    private static final double WING = 54;

    private final Reading reading;
    private final LaunchText text = new LaunchText(ID, 34, 19);

    LaunchTiltStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Launch tilt", PanelLook.disc(LaunchText.PLATE, 6));
        this.reading = subject.reading();
    }

    @Override
    protected boolean canFlip() {
        return false;
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(List.of(LaunchAngle.DECIMALS));
        all.addAll(text.properties());
        all.addAll(List.of(AIRCRAFT, ACCENT, Drawing.TRACK, DISTANCE, AIRCRAFT_LINE, RING_WIDTH, LEVEL_LINE));
        all.addAll(AttitudeReading.adjustments());
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return text.applies(property, input, reading, false);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(4 * RADIUS + input.get(DISTANCE), 2 * RADIUS);
    }

    /** One disc on each side. */
    @Override
    protected Shape panelShape(StyleInput input, double width, double height) {
        double edge = super.panelShape(input, width, height).getBounds2D().getY();
        double size = height - 2 * edge;
        Path2D discs = new Path2D.Double();
        discs.append(new Ellipse2D.Double(edge, edge, size, size), false);
        discs.append(new Ellipse2D.Double(width - edge - size, edge, size, size), false);
        return discs;
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        g.translate(RADIUS, RADIUS);
        paintDisc(g, input, LaunchAngle.ROLL, fromBehind(), 1);
        g.translate(2 * RADIUS + input.get(DISTANCE), 0);
        // The nose points to the right, so pitching up turns it against the clock.
        paintDisc(g, input, LaunchAngle.PITCH, fromTheSide(), -1);
    }

    private void paintDisc(Graphics2D g, StyleInput input, LaunchAngle angle, Shape aircraft, int direction) {
        double ringWidth = input.get(RING_WIDTH);
        double radius = RADIUS - ringWidth / 2;
        double degrees = angle.of(input);
        Drawing.arc(g, radius, 0, 360, ringWidth, BasicStroke.CAP_BUTT, input.color(Drawing.TRACK));
        if (input.get(LEVEL_LINE)) {
            Drawing.line(g, new Line2D.Double(-WING - 18, 0, WING + 18, 0), input.color(Drawing.TRACK), 2);
        }
        if (Double.isFinite(degrees)) {
            for (int side : new int[]{90, 270}) {
                Drawing.tick(g, side, RADIUS - ringWidth - 5, RADIUS, 3, input.color(ACCENT));
                Drawing.arc(g, radius, side, direction * degrees, ringWidth, BasicStroke.CAP_BUTT,
                        input.color(ACCENT));
            }
            Graphics2D turned = (Graphics2D) g.create();
            turned.rotate(Math.toRadians(direction * degrees));
            Drawing.line(turned, aircraft, input.color(AIRCRAFT), input.get(AIRCRAFT_LINE));
            turned.dispose();
        }
        if (text.showsLabel(input)) {
            Lettering label = LaunchText.fit(text.labelFont(input), 90, angle.name());
            label.drawCentered(g, angle.name(), 0, -70, text.labelColor(input));
        }
        Lettering number = LaunchText.fit(text.valueFont(input), 88, angle.text(input), "-000°");
        number.drawCentered(g, angle.text(input), 0, 68, text.textColor(input));
    }

    private static Shape fromBehind() {
        Path2D shape = new Path2D.Double();
        shape.append(new Ellipse2D.Double(-8, -8, 16, 16), false);
        shape.append(new Line2D.Double(-WING, 0, -8, 0), false);
        shape.append(new Line2D.Double(8, 0, WING, 0), false);
        shape.append(new Line2D.Double(0, -8, 0, -24), false);
        return shape;
    }

    private static Shape fromTheSide() {
        Path2D shape = new Path2D.Double();
        shape.moveTo(-WING, -21);
        shape.lineTo(-WING + 3, 0);
        shape.curveTo(-16, 10, 33, 10, WING, 2);
        shape.curveTo(36, -10, 0, -10, -WING + 21, -6);
        shape.lineTo(-WING + 10, -21);
        shape.closePath();
        return shape;
    }
}
