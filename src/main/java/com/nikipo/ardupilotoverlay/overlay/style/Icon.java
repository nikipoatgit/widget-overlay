package com.nikipo.ardupilotoverlay.overlay.style;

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
            new Ellipse2D.Double(11.5, 17, 1, 1));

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
