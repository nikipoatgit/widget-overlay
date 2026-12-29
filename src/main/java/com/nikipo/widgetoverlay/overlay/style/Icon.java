package com.nikipo.widgetoverlay.overlay.style;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

/** Simple line icons, drawn on a 24 x 24 grid. */
public enum Icon {
    SPEED(new Arc2D.Double(3, 4, 18, 18, -30, 240, Arc2D.OPEN), lines(12, 13, 16.5, 8.5)),
    ALTITUDE(lines(2, 20, 9, 7, 13.5, 15, 16, 11, 22, 20, 2, 20)),
    CLIMB(lines(8, 20, 8, 5), lines(4, 9, 8, 5, 12, 9), lines(17, 4, 17, 19), lines(13, 15, 17, 19, 21, 15)),
    COMPASS(new Ellipse2D.Double(3, 3, 18, 18), lines(15.5, 8.5, 13.5, 13.5, 8.5, 15.5, 10.5, 10.5, 15.5, 8.5)),
    ATTITUDE(new Ellipse2D.Double(3, 3, 18, 18), lines(3.5, 14, 20.5, 10)),
    BATTERY(new RoundRectangle2D.Double(2, 7, 17, 10, 4, 4), lines(22, 10.5, 22, 13.5), lines(6, 11, 6, 13),
            lines(10, 11, 10, 13)),
    CURRENT(lines(13, 2, 4, 14, 11, 14, 10, 22, 20, 9.5, 13, 9.5, 13, 2)),
    HOME(lines(3, 11, 12, 3, 21, 11), lines(5.5, 9.5, 5.5, 20, 18.5, 20, 18.5, 9.5), lines(12, 20, 12, 14.5)),
    MODE(lines(21, 3, 14, 21, 10.5, 13.5, 3, 10, 21, 3), lines(21, 3, 10.5, 13.5)),
    POWER(new Arc2D.Double(4, 5, 16, 16, 125, 290, Arc2D.OPEN), lines(12, 2.5, 12, 11)),
    LOCATION(pin(), new Ellipse2D.Double(9.5, 7.5, 5, 5)),
    SATELLITE(lines(9, 12, 12, 9, 15, 12, 12, 15, 9, 12), lines(10, 8, 6, 4, 3, 7, 7, 11),
            lines(14, 16, 18, 20, 21, 17, 17, 13), new Arc2D.Double(3, 13, 8, 8, 180, 90, Arc2D.OPEN)),
    WIND(hook(3, 9, 14, -1), hook(3, 13, 19, -1), hook(3, 17, 12, 1)),
    SIGNAL(new Arc2D.Double(2, 6, 20, 20, 45, 90, Arc2D.OPEN), new Arc2D.Double(6, 10, 12, 12, 45, 90, Arc2D.OPEN),
            new Ellipse2D.Double(11.5, 17, 1, 1)),
    THROTTLE(new RoundRectangle2D.Double(8.5, 2.5, 7, 19, 7, 7), lines(4, 9, 20, 9)),
    G_FORCE(lines(12, 3, 12, 15), lines(7, 10, 12, 15, 17, 10), lines(4, 20, 20, 20)),
    VIBRATION(lines(2, 12, 5.5, 12, 8, 5, 12, 19, 16, 5, 18.5, 12, 22, 12)),
    CHIP(new RoundRectangle2D.Double(6, 6, 12, 12, 3, 3), lines(10, 6, 10, 2.5), lines(14, 6, 14, 2.5),
            lines(10, 18, 10, 21.5), lines(14, 18, 14, 21.5), lines(6, 10, 2.5, 10), lines(6, 14, 2.5, 14),
            lines(18, 10, 21.5, 10), lines(18, 14, 21.5, 14)),
    TEMPERATURE(new Arc2D.Double(8, 13.5, 8, 8, 120, 300, Arc2D.OPEN), lines(10, 14, 10, 4.5),
            new Arc2D.Double(10, 2.5, 4, 4, 0, 180, Arc2D.OPEN), lines(14, 4.5, 14, 14)),
    MESSAGE(lines(3, 4, 21, 4, 21, 16, 12, 16, 7, 21, 7, 16, 3, 16, 3, 4)),
    STICKS(new RoundRectangle2D.Double(2, 7, 9, 10, 3, 3), new RoundRectangle2D.Double(13, 7, 9, 10, 3, 3),
            new Ellipse2D.Double(6, 9.5, 1, 1), new Ellipse2D.Double(18, 12, 1, 1)),
    CHANNELS(lines(4, 20, 4, 10), lines(9.3, 20, 9.3, 4), lines(14.6, 20, 14.6, 13), lines(20, 20, 20, 7)),
    SURFACES(lines(2, 7, 22, 7, 22, 13, 2, 13, 2, 7), lines(12, 13, 13, 18, 20, 18, 19, 13)),
    WAYPOINT(lines(6, 21, 6, 3), lines(6, 4, 19, 4, 15.5, 8.5, 19, 13, 6, 13));

    private static final double GRID = 24;

    private final Path2D shape = new Path2D.Double();

    Icon(Shape... parts) {
        for (Shape part : parts) {
            shape.append(part, false);
        }
    }

    public void draw(Graphics2D g, double x, double y, double size, Color color) {
        Graphics2D icon = Drawing.unflipped(g, x, size);
        icon.translate(x, y);
        icon.scale(size / GRID, size / GRID);
        Drawing.line(icon, shape, color, 2);
        icon.dispose();
    }

    private static Path2D lines(double... points) {
        Path2D path = new Path2D.Double();
        path.moveTo(points[0], points[1]);
        for (int i = 2; i < points.length; i += 2) {
            path.lineTo(points[i], points[i + 1]);
        }
        return path;
    }

    private static Path2D pin() {
        Path2D path = new Path2D.Double();
        path.moveTo(12, 22);
        path.curveTo(12, 22, 5, 15.5, 5, 10);
        path.curveTo(5, 6, 8, 3, 12, 3);
        path.curveTo(16, 3, 19, 6, 19, 10);
        path.curveTo(19, 15.5, 12, 22, 12, 22);
        return path;
    }

    /** A gust of wind that curls up (-1) or down (1) at its end. */
    private static Path2D hook(double x, double y, double endX, int direction) {
        Path2D path = lines(x, y, endX, y);
        path.curveTo(endX + 3.5, y, endX + 3.5, y + direction * 5, endX, y + direction * 5);
        return path;
    }
}
