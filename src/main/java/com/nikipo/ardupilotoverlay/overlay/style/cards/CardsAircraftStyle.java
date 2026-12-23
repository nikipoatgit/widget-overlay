package com.nikipo.ardupilotoverlay.overlay.style.cards;

import com.nikipo.ardupilotoverlay.overlay.style.AttitudeReading;
import com.nikipo.ardupilotoverlay.overlay.style.BaseStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.widget.Attitude;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

/** A card with two small aircraft: one from behind that rolls and one from the side that pitches. */
final class CardsAircraftStyle extends BaseStyle {

    private static final String ID = "cardAircraft";
    private static final FlagProperty LEVEL_LINE =
            new FlagProperty(key(ID, "levelLine"), "Level line", true, Section.DETAILS);
    private static final NumberProperty AIRCRAFT_SIZE =
            new NumberProperty(key(ID, "aircraftSize"), "Aircraft size", 140.0, 60, 400, 10, Section.LAYOUT);
    private static final NumberProperty GAP =
            new NumberProperty(key(ID, "gap"), "Space between", 36.0, 0, 200, 4, Section.LAYOUT);

    private final CardsAngles angles;
    private final ColorProperty aircraft;
    private final ColorProperty track;

    CardsAircraftStyle(CardsTheme theme) {
        super(StyleCategory.CARDS, ID, "Aircraft card", theme.tile());
        angles = new CardsAngles(ID, theme, 50);
        aircraft = Drawing.accent(theme.accent());
        track = Drawing.track(theme.track());
    }

    @Override
    protected boolean canFlip() {
        return false;
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(angles.properties());
        all.addAll(List.of(aircraft, track, AIRCRAFT_SIZE, GAP, LEVEL_LINE));
        all.addAll(AttitudeReading.adjustments());
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return property == track ? input.get(LEVEL_LINE) : angles.applies(property, input);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        double size = input.get(AIRCRAFT_SIZE);
        return new Size(2 * size + input.get(GAP), top(input) + size * 0.68);
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        double size = input.get(AIRCRAFT_SIZE);
        double second = size + input.get(GAP);
        angles.paint(g, input, "ROLL", Attitude::roll, 0, 0, size);
        angles.paint(g, input, "PITCH", Attitude::pitch, second, 0, size);

        Attitude attitude = AttitudeReading.attitude(input);
        double middle = top(input) + size * 0.34;
        // A right roll turns the aircraft with the clock when seen from behind.
        paintAircraft(g, input, fromBehind(), size / 2, middle, attitude == null ? 0 : attitude.roll());
        paintAircraft(g, input, fromSide(), second + size / 2, middle, attitude == null ? 0 : -attitude.pitch());
    }

    private double top(StyleInput input) {
        double numbers = angles.height(input);
        return numbers > 0 ? numbers + 16 : 0;
    }

    private void paintAircraft(Graphics2D g, StyleInput input, Shape shape, double x, double y, double degrees) {
        double size = input.get(AIRCRAFT_SIZE);
        if (input.get(LEVEL_LINE)) {
            Drawing.line(g, new Line2D.Double(x - size / 2 + 2, y, x + size / 2 - 2, y), input.color(track), 3);
        }
        AffineTransform place = AffineTransform.getTranslateInstance(x, y);
        place.rotate(Math.toRadians(degrees));
        place.scale(size / 100, size / 100);
        // Pale without a value, so it does not look like level flight.
        g.setColor(AttitudeReading.attitude(input) == null
                ? Drawing.faded(input.color(aircraft), 0.3) : input.color(aircraft));
        g.fill(place.createTransformedShape(shape));
    }

    /** Wings, body and fin, 92 units wide around the origin. */
    private static Shape fromBehind() {
        Path2D wings = new Path2D.Double();
        wings.moveTo(-46, -3);
        wings.lineTo(0, -4);
        wings.lineTo(46, -3);
        wings.lineTo(46, -0.5);
        wings.lineTo(0, 5);
        wings.lineTo(-46, -0.5);
        wings.closePath();
        Area all = new Area(wings);
        all.add(new Area(new Ellipse2D.Double(-8, -8, 16, 16)));
        all.add(new Area(new RoundRectangle2D.Double(-1.7, -24, 3.4, 20, 3, 3)));
        all.add(new Area(new RoundRectangle2D.Double(-15, -24, 30, 3.4, 3, 3)));
        return all;
    }

    /** Body and fin with the nose on the right, 92 units long around the origin. */
    private static Shape fromSide() {
        Path2D body = new Path2D.Double();
        body.moveTo(46, 1);
        body.curveTo(40, -6, 28, -9, 14, -9);
        body.curveTo(-6, -9, -22, -5, -34, -3);
        body.lineTo(-41, -19);
        body.lineTo(-47, -19);
        body.lineTo(-45, 1);
        body.curveTo(-28, 5, -8, 8, 14, 8);
        body.curveTo(30, 8, 40, 6, 46, 1);
        body.closePath();
        return body;
    }
}
