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
        bySpeed = fields.condition("bySpeed");
        path = fields.color("path");
        slow = fields.color("slow");
        fast = fields.color("fast");
        // Of the path ahead and the rings.
        track = fields.color("track");
        lineWidth = fields.numberFrom(0, "lineWidth");
        arrow = fields.condition("arrow");
        aircraftSize = fields.number("aircraftSize");
        // Of the aircraft and all text.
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
        double pixelsPerMeter = scale(input, position.route());
        AffineTransform toWidget = transform(input, position, pixelsPerMeter);
        if (rings.test(input)) {
            paintRings(inside, input, toWidget, position, pixelsPerMeter);
        }
        paintPath(inside, input, position, toWidget);
        inside.dispose();

        paintAircraft(g, input, position, toWidget);
        if (north.test(input)) {
            paintNorth(g, input, position, w - 30, 38);
        }
        if (scaleBar.test(input)) {
            paintScaleBar(g, input, pixelsPerMeter, h);
        }
    }

    private double scale(StyleInput input, Route route) {
        double w = width.applyAsDouble(input);
        double h = height.applyAsDouble(input);
        if (follow.test(input)) {
            return Math.min(w, h) / 2 / radius.applyAsDouble(input);
        }
        double metersX = Math.max(MIN_EXTENT_METERS, route.maxX() - route.minX());
        double metersY = Math.max(MIN_EXTENT_METERS, route.maxY() - route.minY());
        if (headingUp.test(input) || window.apply(input) instanceof Ellipse2D) {
            // Must fit at any angle.
            metersX = Math.hypot(metersX, metersY);
            metersY = metersX;
        }
        return Math.min((w - 2 * PADDING) / metersX, (h - 2 * PADDING) / metersY);
    }

    /** From metres with north up to the widget, where y points down. */
    private AffineTransform transform(StyleInput input, MapPosition position, double pixelsPerMeter) {
        Route route = position.route();
        boolean following = follow.test(input);
        AffineTransform transform =
                AffineTransform.getTranslateInstance(width.applyAsDouble(input) / 2, height.applyAsDouble(input) / 2);
        transform.rotate(Math.toRadians(-rotation(input, position)));
        transform.scale(pixelsPerMeter, -pixelsPerMeter);
        transform.translate(-(following ? position.x() : (route.minX() + route.maxX()) / 2),
                -(following ? position.y() : (route.minY() + route.maxY()) / 2));
        return transform;
    }

    /** The compass direction at the top of the map. */
    private double rotation(StyleInput input, MapPosition position) {
        return headingUp.test(input) ? position.heading() : 0;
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
