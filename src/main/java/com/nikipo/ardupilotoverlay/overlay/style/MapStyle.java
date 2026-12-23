package com.nikipo.ardupilotoverlay.overlay.style;

import com.nikipo.ardupilotoverlay.overlay.widget.MapPosition;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ChoiceProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;
import com.nikipo.ardupilotoverlay.telemetry.Route;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.List;
import java.util.function.Consumer;

/** The path flown so far and the aircraft on it. The styles are different settings of the same map. */
public class MapStyle extends BaseStyle {

    private static final ColorProperty SLOW = new ColorProperty("map.slow", "Slow", "#38bdf8ff", Section.COLORS);
    private static final ColorProperty FAST = new ColorProperty("map.fast", "Fast", "#fb7185ff", Section.COLORS);
    private static final NumberProperty LINE_WIDTH =
            new NumberProperty("map.line", "Path width", 5.0, 1, 30, 1, Section.DETAILS);
    private static final NumberProperty DOT_SIZE =
            new NumberProperty("map.dotSize", "Aircraft size", 18.0, 4, 80, 2, Section.DETAILS);
    public static final NumberProperty RADIUS =
            new NumberProperty("map.radius", "Follow: radius (m)", 150.0, 10, 20_000, 10, Section.SCALE);
    private static final FlagProperty START = new FlagProperty("map.start", "Start point", true, Section.DETAILS);

    private static final double PADDING = 34;
    /** Keeps the view steady when the aircraft hardly moved. */
    private static final double MIN_EXTENT_METERS = 20;

    protected final NumberProperty width;
    protected final NumberProperty height;
    private final ChoiceProperty view;
    public final ChoiceProperty up;
    private final ChoiceProperty marker;
    private final ChoiceProperty coloring;
    private final FlagProperty wholePath;
    private final FlagProperty north;
    private final FlagProperty scaleBar;
    public final FlagProperty rings;
    protected final ColorProperty path;
    private final ColorProperty dot;
    /** Also for subclasses that draw more unfilled parts. */
    public final ColorProperty track;
    public final ChoiceProperty font;

    public MapStyle(StyleCategory category, String id, String name, MapLook look) {
        super(category, id, name, look.panel());
        boolean follow = look.follow();
        // These make up the style, so each style keeps its own values.
        this.width = new NumberProperty(key(id, "width"), "Width", look.width(), 100, 1900, 20, Section.LAYOUT);
        this.height = new NumberProperty(key(id, "height"), "Height", look.height(), 100, 1050, 20, Section.LAYOUT);
        this.view = new ChoiceProperty(key(id, "view"), "View", follow ? "Follow" : "Whole flight",
                List.of("Whole flight", "Follow"), Section.CONTENT);
        this.up = new ChoiceProperty(key(id, "up"), "Top of the map", follow ? "Heading" : "North",
                List.of("North", "Heading"), Section.CONTENT);
        this.marker = new ChoiceProperty(key(id, "marker"), "Aircraft symbol", look.arrow() ? "Arrow" : "Dot",
                List.of("Dot", "Arrow"), Section.DETAILS);
        this.coloring = new ChoiceProperty(key(id, "coloring"), "Path colour", look.colorBySpeed() ? "Speed" : "Accent",
                List.of("Accent", "Speed"), Section.DETAILS);
        this.wholePath = new FlagProperty(key(id, "wholePath"), "Show path ahead", !follow, Section.CONTENT);
        this.north = new FlagProperty(key(id, "north"), "North arrow", look.northArrow(), Section.DETAILS);
        this.scaleBar = new FlagProperty(key(id, "scaleBar"), "Scale", look.scaleBar(), Section.DETAILS);
        this.rings = new FlagProperty(key(id, "rings"), "Distance rings", look.rings(), Section.DETAILS);
        this.path = Drawing.accent(look.pathColor());
        this.dot = new ColorProperty("map.dot", "Aircraft and text", look.dotColor(), Section.COLORS);
        this.track = Drawing.track(look.trackColor());
        this.font = new ChoiceProperty(key(id, "font"), "Font", look.font(), Lettering.NAMES, Section.TEXT);
    }

    @Override
    protected final boolean canFlip() {
        return false;
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        return List.of(width, height, view, up, wholePath, path, dot, SLOW, FAST, track, coloring,
                LINE_WIDTH, marker, DOT_SIZE, START, north, scaleBar, rings, RADIUS, font);
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        boolean bySpeed = input.get(coloring).equals("Speed");
        if (property == SLOW || property == FAST) {
            return bySpeed;
        }
        if (property == path) {
            return !bySpeed;
        }
        if (property == RADIUS) {
            return input.get(view).equals("Follow");
        }
        if (property == track) {
            return input.get(wholePath) || input.get(rings);
        }
        return property != font || input.get(north) || input.get(rings);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(input.get(width), input.get(height));
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        double w = input.get(width);
        double h = input.get(height);
        Shape face = face(input);
        if (!(input.value() instanceof MapPosition position)) {
            Lettering.of(input.get(font), 30).drawCentered(g, "NO POSITION", w / 2, h / 2, input.color(dot));
            return;
        }

        Graphics2D inside = (Graphics2D) g.create();
        inside.clip(face);
        double pixelsPerMeter = scale(input, position.route());
        AffineTransform toWidget = transform(input, position, pixelsPerMeter);
        if (input.get(rings)) {
            paintRings(inside, input, toWidget, position, pixelsPerMeter);
        }
        paintPath(inside, input, position, toWidget);
        inside.dispose();

        paintAircraft(g, input, position, toWidget);
        if (input.get(north)) {
            paintNorth(g, input, position, w - 30, 38);
        }
        if (input.get(scaleBar)) {
            paintScaleBar(g, input, pixelsPerMeter, h);
        }
    }

    private Shape face(StyleInput input) {
        return panelShape(input, input.get(width), input.get(height));
    }

    private double scale(StyleInput input, Route route) {
        double w = input.get(width);
        double h = input.get(height);
        if (input.get(view).equals("Follow")) {
            return Math.min(w, h) / 2 / input.get(RADIUS);
        }
        double metersX = Math.max(MIN_EXTENT_METERS, route.maxX() - route.minX());
        double metersY = Math.max(MIN_EXTENT_METERS, route.maxY() - route.minY());
        if (input.get(up).equals("Heading") || face(input) instanceof Ellipse2D) {
            // Must fit at any angle.
            metersX = Math.hypot(metersX, metersY);
            metersY = metersX;
        }
        return Math.min((w - 2 * PADDING) / metersX, (h - 2 * PADDING) / metersY);
    }

    /** From metres with north up to the widget, where y points down. */
    private AffineTransform transform(StyleInput input, MapPosition position, double pixelsPerMeter) {
        Route route = position.route();
        boolean follow = input.get(view).equals("Follow");
        AffineTransform transform = AffineTransform.getTranslateInstance(input.get(width) / 2, input.get(height) / 2);
        transform.rotate(Math.toRadians(-rotation(input, position)));
        transform.scale(pixelsPerMeter, -pixelsPerMeter);
        transform.translate(-(follow ? position.x() : (route.minX() + route.maxX()) / 2),
                -(follow ? position.y() : (route.minY() + route.maxY()) / 2));
        return transform;
    }

    /** The compass direction at the top of the map. */
    private double rotation(StyleInput input, MapPosition position) {
        return input.get(up).equals("Heading") ? position.heading() : 0;
    }

    private void paintPath(Graphics2D g, StyleInput input, MapPosition position, AffineTransform toWidget) {
        Route route = position.route();
        double lineWidth = input.get(LINE_WIDTH);
        if (input.get(wholePath)) {
            Path2D ahead = new Path2D.Double();
            ahead.moveTo(position.x(), position.y());
            for (int i = position.passed(); i < route.size(); i++) {
                ahead.lineTo(route.x(i), route.y(i));
            }
            Drawing.line(g, toWidget.createTransformedShape(ahead), input.color(track), lineWidth * 0.6);
        }
        if (position.passed() == 0) {
            return;
        }
        if (input.get(coloring).equals("Speed")) {
            paintSpeedPath(g, input, position, toWidget, lineWidth);
        } else {
            Path2D flown = new Path2D.Double();
            flown.moveTo(route.x(0), route.y(0));
            for (int i = 1; i < position.passed(); i++) {
                flown.lineTo(route.x(i), route.y(i));
            }
            flown.lineTo(position.x(), position.y());
            Drawing.line(g, toWidget.createTransformedShape(flown), input.color(path), lineWidth);
        }
        if (input.get(START)) {
            Point2D start = toWidget.transform(new Point2D.Double(route.x(0), route.y(0)), null);
            double radius = lineWidth * 1.4;
            Drawing.line(g, new Ellipse2D.Double(start.getX() - radius, start.getY() - radius,
                    2 * radius, 2 * radius), input.color(dot), 3);
        }
    }

    private void paintSpeedPath(Graphics2D g, StyleInput input, MapPosition position,
                                AffineTransform toWidget, double lineWidth) {
        Route route = position.route();
        double fastest = 0.1;
        for (int i = 0; i < route.size(); i++) {
            fastest = Math.max(fastest, route.speed(i));
        }
        Color slow = input.color(SLOW);
        Color fast = input.color(FAST);
        double top = fastest;
        Consumer<Graphics2D> parts = line -> {
            for (int i = 0; i < position.passed(); i++) {
                boolean last = i == position.passed() - 1;
                Line2D part = new Line2D.Double(route.x(i), route.y(i),
                        last ? position.x() : route.x(i + 1), last ? position.y() : route.y(i + 1));
                Drawing.line(line, toWidget.createTransformedShape(part),
                        Drawing.mix(slow, fast, route.speed(i) / top), lineWidth);
            }
        };
        if (slow.getAlpha() == 255 && fast.getAlpha() == 255) {
            parts.accept(g);
        } else {
            Drawing.joined(g, new Rectangle2D.Double(0, 0, input.get(width), input.get(height)), parts);
        }
    }

    private void paintAircraft(Graphics2D g, StyleInput input, MapPosition position, AffineTransform toWidget) {
        Point2D point = toWidget.transform(new Point2D.Double(position.x(), position.y()), null);
        double size = input.get(DOT_SIZE);
        Graphics2D symbol = (Graphics2D) g.create();
        symbol.translate(point.getX(), point.getY());
        if (input.get(marker).equals("Arrow")) {
            symbol.rotate(Math.toRadians(position.heading() - rotation(input, position)));
            Path2D arrow = new Path2D.Double();
            arrow.moveTo(0, -size);
            arrow.lineTo(size * 0.7, size * 0.8);
            arrow.lineTo(0, size * 0.4);
            arrow.lineTo(-size * 0.7, size * 0.8);
            arrow.closePath();
            symbol.setColor(input.color(dot));
            symbol.fill(arrow);
        } else {
            Color halo = input.color(dot);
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
        double half = Math.min(input.get(width), input.get(height)) / 2;
        for (double part : new double[]{0.5, 0.97}) {
            double radius = half * part;
            Drawing.line(g, new Ellipse2D.Double(center.getX() - radius, center.getY() - radius,
                    2 * radius, 2 * radius), input.color(track), 2);
        }
        String distance = NumberReading.format(input.units().convert(half / 2 / pixelsPerMeter, "m"), 0)
                + " " + input.units().unitFor("m").strip();
        Lettering.label(17).drawCentered(g, distance, center.getX() + half * 0.5, center.getY() - half * 0.42,
                input.color(dot));

        double angle = Math.toRadians(-rotation(input, position));
        Lettering.of(input.get(font), 24).drawCentered(g, "N", center.getX() + Math.sin(angle) * half * 0.83,
                center.getY() - Math.cos(angle) * half * 0.83, input.color(dot));
    }

    private void paintNorth(Graphics2D g, StyleInput input, MapPosition position, double x, double y) {
        Graphics2D arrow = (Graphics2D) g.create();
        arrow.translate(x, y);
        arrow.rotate(Math.toRadians(-rotation(input, position)));
        Drawing.pointer(arrow, 0, -20, 13, 0, input.color(dot));
        Lettering.of(input.get(font), 20).drawCentered(arrow, "N", 0, 6, input.color(dot));
        arrow.dispose();
    }

    /** A line with a round length of about a quarter of the map. */
    private void paintScaleBar(Graphics2D g, StyleInput input, double pixelsPerMeter, double h) {
        double pixelsPerUnit = pixelsPerMeter / input.units().convert(1, "m");
        double wanted = input.get(width) / 4 / pixelsPerUnit;
        double power = Math.pow(10, Math.floor(Math.log10(wanted)));
        double length = power * (wanted / power >= 5 ? 5 : wanted / power >= 2 ? 2 : 1);
        double end = 20 + length * pixelsPerUnit;
        Drawing.line(g, new Line2D.Double(20, h - 20, end, h - 20), input.color(dot), 3);
        Lettering.label(17).draw(g, NumberReading.format(length, length < 1 ? 1 : 0) + " "
                + input.units().unitFor("m").strip(), 20, h - 29, input.color(dot));
    }
}
