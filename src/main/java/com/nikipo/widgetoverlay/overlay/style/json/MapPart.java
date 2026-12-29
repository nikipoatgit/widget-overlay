package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.style.Drawing;
import com.nikipo.widgetoverlay.overlay.style.Lettering;
import com.nikipo.widgetoverlay.overlay.style.NumberReading;
import com.nikipo.widgetoverlay.overlay.style.Subject;
import com.nikipo.widgetoverlay.overlay.widget.MapPosition;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;
import com.nikipo.widgetoverlay.overlay.widget.WidgetStyle.Size;
import com.nikipo.widgetoverlay.telemetry.Route;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

/**
 * The path flown so far and the aircraft on it, inside the outline of the panel.
 *
 * <p>With "slant", the degrees by which the background leans, the map takes the part that is inside the
 * background at every height. Without a background its own outline leans.
 */
final class MapPart implements Part {

    private static final double PADDING = 34;
    /** Keeps the view steady when the aircraft hardly moved. */
    private static final double MIN_EXTENT_METERS = 20;

    /** A leaning background does not make the map narrower than this. */
    private static final double NARROWEST = 100;

    /** From the middle of a waypoint to its corners. */
    private static final double WAYPOINT_SIZE = 5.5;
    /** Free space between a waypoint and the line to the next one. */
    private static final double WAYPOINT_GAP = 4;
    private static final Lettering WAYPOINT_NUMBER = Lettering.label(17);
    /** From the middle of a waypoint to the middle of its number. */
    private static final double NUMBER_DISTANCE = 18;

    private final ToDoubleFunction<StyleInput> whole;
    /** Without the cut. */
    private final ToDoubleFunction<StyleInput> width;
    private final ToDoubleFunction<StyleInput> height;
    private final Function<StyleInput, Shape> window;
    /** Room on both sides together that a leaning background takes. */
    private final ToDoubleFunction<StyleInput> cut;
    private final Predicate<StyleInput> follow;
    private final ToDoubleFunction<StyleInput> radius;
    private final Predicate<StyleInput> headingUp;
    private final Predicate<StyleInput> ahead;
    private final Predicate<StyleInput> start;
    private final Predicate<StyleInput> waypoints;
    private final Predicate<StyleInput> bySpeed;
    private final Function<StyleInput, Color> path;
    private final Function<StyleInput, Color> slow;
    private final Function<StyleInput, Color> fast;
    private final Function<StyleInput, Color> track;
    private final ToDoubleFunction<StyleInput> lineWidth;
    private final Predicate<StyleInput> arrow;
    private final ToDoubleFunction<StyleInput> aircraftSize;
    private final Function<StyleInput, Color> ink;
    private final Predicate<StyleInput> north;
    private final Predicate<StyleInput> scaleBar;
    private final Predicate<StyleInput> rings;
    private final Function<StyleInput, String> font;

    MapPart(Fields fields) {
        if (fields.kind() != Subject.Kind.MAP) {
            throw fields.error("needs a route, which " + fields.kind() + " does not have");
        }
        whole = fields.numberFrom(1, "width");
        height = fields.numberFrom(1, "height");
        Predicate<StyleInput> panelShown = fields.panelShown();
        ToDoubleFunction<StyleInput> slant = fields.numberOr("slant", 0);
        cut = input -> panelShown.test(input) ? Math.min(whole.applyAsDouble(input) / 2,
                Math.abs(SlantedPart.factor(slant.applyAsDouble(input))) * height.applyAsDouble(input)) : 0;
        width = input -> Math.max(Math.min(NARROWEST, whole.applyAsDouble(input)),
                whole.applyAsDouble(input) - cut.applyAsDouble(input));
        Function<StyleInput, Shape> upright = fields.panelShape(width, height);
        window = input -> SlantedPart.inSameRoom(upright.apply(input),
                panelShown.test(input) ? 0 : slant.applyAsDouble(input));
        // Moves with the aircraft and shows this many metres around it, instead of the whole flight.
        follow = fields.condition("follow");
        radius = fields.numberFrom(1, "radius");
        headingUp = fields.condition("headingUp");
        ahead = fields.condition("ahead");
        start = fields.condition("start");
        waypoints = fields.has("waypoints") ? fields.condition("waypoints") : input -> false;
        bySpeed = fields.condition("bySpeed");
        path = fields.color("path");
        slow = fields.color("slow");
        fast = fields.color("fast");
        // Of the path ahead and the rings.
        track = fields.color("track");
        lineWidth = fields.numberFrom(0, "lineWidth");
        arrow = fields.condition("arrow");
        aircraftSize = fields.number("aircraftSize");
        // Of the aircraft, the waypoints and all text.
        ink = fields.color("color");
        north = fields.condition("north");
        scaleBar = fields.condition("scaleBar");
        rings = fields.condition("rings");
        font = fields.choice("font", Fields.FONTS);
    }

    @Override
    public Size size(StyleInput input) {
        return new Size(whole.applyAsDouble(input), height.applyAsDouble(input));
    }

    @Override
    public void paint(Graphics2D g, StyleInput input) {
        g.translate(cut.applyAsDouble(input) / 2, 0);
        double w = width.applyAsDouble(input);
        double h = height.applyAsDouble(input);
        if (!(input.value() instanceof MapPosition position)) {
            Lettering.of(font.apply(input), 30).drawCentered(g, "NO POSITION", w / 2, h / 2, ink.apply(input));
            return;
        }

        Graphics2D inside = (Graphics2D) g.create();
        inside.clip(window.apply(input));
        List<Route.Point> mission = waypoints.test(input) ? position.route().waypoints() : List.of();
        Limits limits = Limits.of(position.route(), mission);
        double pixelsPerMeter = scale(input, limits);
        AffineTransform toWidget = transform(input, position, limits, pixelsPerMeter);
        List<Point2D> places = mission.stream()
                .map(point -> toWidget.transform(new Point2D.Double(point.x(), point.y()), null)).toList();
        if (rings.test(input)) {
            paintRings(inside, input, toWidget, position, pixelsPerMeter);
        }
        paintWaypointLine(inside, input, places);
        paintPath(inside, input, position, toWidget);
        paintWaypoints(inside, input, mission, places);
        inside.dispose();

        paintAircraft(g, input, position, toWidget);
        if (north.test(input)) {
            paintNorth(g, input, position, w - 30, 38);
        }
        if (scaleBar.test(input)) {
            paintScaleBar(g, input, pixelsPerMeter, h);
        }
    }

    /** What the view of the whole flight contains, in metres. */
    private record Limits(double minX, double minY, double maxX, double maxY) {

        static Limits of(Route route, List<Route.Point> waypoints) {
            Limits limits = new Limits(route.minX(), route.minY(), route.maxX(), route.maxY());
            for (Route.Point point : waypoints) {
                limits = new Limits(Math.min(limits.minX, point.x()), Math.min(limits.minY, point.y()),
                        Math.max(limits.maxX, point.x()), Math.max(limits.maxY, point.y()));
            }
            return limits;
        }
    }

    private double scale(StyleInput input, Limits limits) {
        double w = width.applyAsDouble(input);
        double h = height.applyAsDouble(input);
        if (follow.test(input)) {
            return Math.min(w, h) / 2 / radius.applyAsDouble(input);
        }
        double metersX = Math.max(MIN_EXTENT_METERS, limits.maxX() - limits.minX());
        double metersY = Math.max(MIN_EXTENT_METERS, limits.maxY() - limits.minY());
        if (headingUp.test(input) || window.apply(input) instanceof Ellipse2D) {
            // Must fit at any angle.
            metersX = Math.hypot(metersX, metersY);
            metersY = metersX;
        }
        return Math.min((w - 2 * PADDING) / metersX, (h - 2 * PADDING) / metersY);
    }

    /** From metres with north up to the widget, where y points down. */
    private AffineTransform transform(StyleInput input, MapPosition position, Limits limits, double pixelsPerMeter) {
        boolean following = follow.test(input);
        AffineTransform transform =
                AffineTransform.getTranslateInstance(width.applyAsDouble(input) / 2, height.applyAsDouble(input) / 2);
        transform.rotate(Math.toRadians(-rotation(input, position)));
        transform.scale(pixelsPerMeter, -pixelsPerMeter);
        transform.translate(-(following ? position.x() : (limits.minX() + limits.maxX()) / 2),
                -(following ? position.y() : (limits.minY() + limits.maxY()) / 2));
        return transform;
    }

    /** The compass direction at the top of the map. */
    private double rotation(StyleInput input, MapPosition position) {
        return headingUp.test(input) ? position.heading() : 0;
    }

    private void paintWaypointLine(Graphics2D g, StyleInput input, List<Point2D> places) {
        Path2D line = new Path2D.Double();
        for (int i = 1; i < places.size(); i++) {
            Point2D from = places.get(i - 1);
            Point2D to = places.get(i);
            double free = (WAYPOINT_SIZE + WAYPOINT_GAP) / from.distance(to);
            if (free < 0.5) {
                double wayX = (to.getX() - from.getX()) * free;
                double wayY = (to.getY() - from.getY()) * free;
                line.moveTo(from.getX() + wayX, from.getY() + wayY);
                line.lineTo(to.getX() - wayX, to.getY() - wayY);
            }
        }
        Drawing.line(g, line, Drawing.faded(ink.apply(input), 0.6), 1.5);
    }

    private void paintWaypoints(Graphics2D g, StyleInput input, List<Route.Point> mission, List<Point2D> places) {
        Color color = ink.apply(input);
        List<Point2D> numbers = new ArrayList<>();
        List<Rectangle2D> taken = takenByLabels(input);
        for (int i = 0; i < places.size(); i++) {
            Point2D place = places.get(i);
            Path2D mark = new Path2D.Double();
            mark.moveTo(place.getX(), place.getY() - WAYPOINT_SIZE);
            mark.lineTo(place.getX() + WAYPOINT_SIZE, place.getY());
            mark.lineTo(place.getX(), place.getY() + WAYPOINT_SIZE);
            mark.lineTo(place.getX() - WAYPOINT_SIZE, place.getY());
            mark.closePath();
            g.setColor(color);
            g.fill(mark);

            Point2D number = numberPlace(places, i, numbers, taken);
            if (number != null) {
                numbers.add(number);
                WAYPOINT_NUMBER.drawCentered(g, String.valueOf(mission.get(i).number()), number.getX(), number.getY(),
                        color);
            }
        }
    }

    /**
     * Beside the waypoint, if possible on the outer side of the turn, where neither the line nor the path is in the
     * way. Null if there is no room: in a dense mission, some numbers are better than unreadable ones.
     */
    private static Point2D numberPlace(List<Point2D> places, int index, List<Point2D> numbers,
                                       List<Rectangle2D> taken) {
        Point2D place = places.get(index);
        Point2D before = direction(place, places.get(Math.max(0, index - 1)));
        Point2D after = direction(place, places.get(Math.min(places.size() - 1, index + 1)));
        double x = -before.getX() - after.getX();
        double y = -before.getY() - after.getY();
        // On a straight line, or without other waypoints, there is no outer side.
        double outer =
                Math.hypot(x, y) > 0.01 ? Math.atan2(y, x) : Math.atan2(after.getY(), after.getX()) - Math.PI / 2;
        for (int turn : new int[]{0, 45, -45, 90, -90, 180}) {
            double angle = outer + Math.toRadians(turn);
            Point2D number = new Point2D.Double(place.getX() + Math.cos(angle) * NUMBER_DISTANCE,
                    place.getY() + Math.sin(angle) * NUMBER_DISTANCE);
            if (numbers.stream().allMatch(other -> other.distance(number) > NUMBER_DISTANCE)
                    && places.stream().allMatch(other -> other.distance(number) > NUMBER_DISTANCE * 0.75)
                    && taken.stream().noneMatch(area -> area.contains(number))) {
                return number;
            }
        }
        return null;
    }

    /** Where the scale and the north arrow are. In a moving map, numbers do not avoid them, or they would jump. */
    private List<Rectangle2D> takenByLabels(StyleInput input) {
        List<Rectangle2D> taken = new ArrayList<>();
        if (follow.test(input) || headingUp.test(input)) {
            return taken;
        }
        double w = width.applyAsDouble(input);
        if (scaleBar.test(input)) {
            double h = height.applyAsDouble(input);
            taken.add(new Rectangle2D.Double(0, h - 60, 100, 60));
            taken.add(new Rectangle2D.Double(0, h - 34, w / 4 + 30, 34));
        }
        if (north.test(input)) {
            taken.add(new Rectangle2D.Double(w - 55, 0, 55, 70));
        }
        return taken;
    }

    /** With the length 1, or 0 if both are at the same place. */
    private static Point2D direction(Point2D from, Point2D to) {
        double distance = from.distance(to);
        return distance == 0 ? new Point2D.Double()
                : new Point2D.Double((to.getX() - from.getX()) / distance, (to.getY() - from.getY()) / distance);
    }

    private void paintPath(Graphics2D g, StyleInput input, MapPosition position, AffineTransform toWidget) {
        Route route = position.route();
        double wide = lineWidth.applyAsDouble(input);
        if (ahead.test(input)) {
            Path2D rest = new Path2D.Double();
            rest.moveTo(position.x(), position.y());
            for (int i = position.passed(); i < route.size(); i++) {
                rest.lineTo(route.x(i), route.y(i));
            }
            Drawing.line(g, toWidget.createTransformedShape(rest), track.apply(input), wide * 0.6);
        }
        if (position.passed() == 0) {
            return;
        }
        if (bySpeed.test(input)) {
            paintSpeedPath(g, input, position, toWidget, wide);
        } else {
            Path2D flown = new Path2D.Double();
            flown.moveTo(route.x(0), route.y(0));
            for (int i = 1; i < position.passed(); i++) {
                flown.lineTo(route.x(i), route.y(i));
            }
            flown.lineTo(position.x(), position.y());
            Drawing.line(g, toWidget.createTransformedShape(flown), path.apply(input), wide);
        }
        if (start.test(input)) {
            Point2D first = toWidget.transform(new Point2D.Double(route.x(0), route.y(0)), null);
            double size = wide * 1.4;
            Drawing.line(g, new Ellipse2D.Double(first.getX() - size, first.getY() - size, 2 * size, 2 * size),
                    ink.apply(input), 3);
        }
    }

    private void paintSpeedPath(Graphics2D g, StyleInput input, MapPosition position,
                                AffineTransform toWidget, double wide) {
        Route route = position.route();
        double fastest = 0.1;
        for (int i = 0; i < route.size(); i++) {
            fastest = Math.max(fastest, route.speed(i));
        }
        Color slowest = slow.apply(input);
        Color quickest = fast.apply(input);
        double top = fastest;
        Consumer<Graphics2D> parts = line -> {
            for (int i = 0; i < position.passed(); i++) {
                boolean last = i == position.passed() - 1;
                Line2D part = new Line2D.Double(route.x(i), route.y(i),
                        last ? position.x() : route.x(i + 1), last ? position.y() : route.y(i + 1));
                Drawing.line(line, toWidget.createTransformedShape(part),
                        Drawing.mix(slowest, quickest, route.speed(i) / top), wide);
            }
        };
        if (slowest.getAlpha() == 255 && quickest.getAlpha() == 255) {
            parts.accept(g);
        } else {
            Drawing.joined(g, new Rectangle2D.Double(0, 0, width.applyAsDouble(input), height.applyAsDouble(input)),
                    parts);
        }
    }

    private void paintAircraft(Graphics2D g, StyleInput input, MapPosition position, AffineTransform toWidget) {
        Point2D point = toWidget.transform(new Point2D.Double(position.x(), position.y()), null);
        double size = aircraftSize.applyAsDouble(input);
        Graphics2D symbol = (Graphics2D) g.create();
        symbol.translate(point.getX(), point.getY());
        if (arrow.test(input)) {
            symbol.rotate(Math.toRadians(position.heading() - rotation(input, position)));
            Path2D shape = new Path2D.Double();
            shape.moveTo(0, -size);
            shape.lineTo(size * 0.7, size * 0.8);
            shape.lineTo(0, size * 0.4);
            shape.lineTo(-size * 0.7, size * 0.8);
            shape.closePath();
            symbol.setColor(ink.apply(input));
            symbol.fill(shape);
        } else {
            Color halo = ink.apply(input);
            symbol.setColor(new Color(halo.getRed(), halo.getGreen(), halo.getBlue(), halo.getAlpha() / 4));
            symbol.fill(new Ellipse2D.Double(-size, -size, 2 * size, 2 * size));
            symbol.setColor(halo);
            symbol.fill(new Ellipse2D.Double(-size / 2, -size / 2, size, size));
        }
        symbol.dispose();
    }

    private void paintRings(Graphics2D g, StyleInput input, AffineTransform toWidget, MapPosition position,
                            double pixelsPerMeter) {
        Point2D center = toWidget.transform(new Point2D.Double(position.x(), position.y()), null);
        double half = Math.min(width.applyAsDouble(input), height.applyAsDouble(input)) / 2;
        for (double part : new double[]{0.5, 0.97}) {
            double size = half * part;
            Drawing.line(g, new Ellipse2D.Double(center.getX() - size, center.getY() - size, 2 * size, 2 * size),
                    track.apply(input), 2);
        }
        String distance = NumberReading.format(input.units().convert(half / 2 / pixelsPerMeter, "m"), 0)
                + " " + input.units().unitFor("m").strip();
        Lettering.label(17).drawCentered(g, distance, center.getX() + half * 0.5, center.getY() - half * 0.42,
                ink.apply(input));

        double angle = Math.toRadians(-rotation(input, position));
        Lettering.of(font.apply(input), 24).drawCentered(g, "N", center.getX() + Math.sin(angle) * half * 0.83,
                center.getY() - Math.cos(angle) * half * 0.83, ink.apply(input));
    }

    private void paintNorth(Graphics2D g, StyleInput input, MapPosition position, double x, double y) {
        Graphics2D turned = (Graphics2D) g.create();
        turned.translate(x, y);
        turned.rotate(Math.toRadians(-rotation(input, position)));
        Drawing.pointer(turned, 0, -20, 13, 0, ink.apply(input));
        Lettering.of(font.apply(input), 20).drawCentered(turned, "N", 0, 6, ink.apply(input));
        turned.dispose();
    }

    /** A line with a round length of about a quarter of the map. */
    private void paintScaleBar(Graphics2D g, StyleInput input, double pixelsPerMeter, double h) {
        double pixelsPerUnit = pixelsPerMeter / input.units().convert(1, "m");
        double wanted = width.applyAsDouble(input) / 4 / pixelsPerUnit;
        double power = Math.pow(10, Math.floor(Math.log10(wanted)));
        double length = power * (wanted / power >= 5 ? 5 : wanted / power >= 2 ? 2 : 1);
        double end = 20 + length * pixelsPerUnit;
        Drawing.line(g, new Line2D.Double(20, h - 20, end, h - 20), ink.apply(input), 3);
        Lettering.label(17).draw(g, NumberReading.format(length, length < 1 ? 1 : 0) + " "
                + input.units().unitFor("m").strip(), 20, h - 29, ink.apply(input));
    }
}
