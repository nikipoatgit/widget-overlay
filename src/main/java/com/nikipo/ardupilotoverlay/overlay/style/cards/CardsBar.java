package com.nikipo.ardupilotoverlay.overlay.style.cards;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;

/** Draws a bar that can be divided into cells, lying or standing. */
final class CardsBar {

    private CardsBar() {
    }

    /**
     * @param from  start of the filled part, as a fraction of the length
     * @param to    end of the filled part; may be before its start
     * @param cells number of parts with gaps between them
     */
    static void paint(Graphics2D g, Rectangle2D area, double from, double to, int cells, Color fill, Color track) {
        boolean upright = area.getHeight() > area.getWidth();
        double length = upright ? area.getHeight() : area.getWidth();
        double thickness = upright ? area.getWidth() : area.getHeight();
        double gap = Math.min(5, length / cells / 3);
        double cell = (length + gap) / cells;
        double corner = Math.min(cells == 1 ? thickness : 7, thickness);
        double low = Math.min(from, to) * length;
        double high = Math.max(from, to) * length;
        for (int i = 0; i < cells; i++) {
            double start = i * cell;
            double end = start + cell - gap;
            g.setColor(track);
            g.fill(part(area, upright, start, end, corner));
            double filledFrom = Math.max(low, start);
            double filledTo = Math.min(high, end);
            if (filledTo - filledFrom > 0.5) {
                g.setColor(fill);
                g.fill(part(area, upright, filledFrom, filledTo, corner));
            }
        }
    }

    /** Standing bars grow upwards. */
    private static RoundRectangle2D part(Rectangle2D area, boolean upright, double start, double end, double corner) {
        double round = Math.min(corner, end - start);
        return upright
                ? new RoundRectangle2D.Double(area.getX(), area.getMaxY() - end, area.getWidth(), end - start,
                        round, round)
                : new RoundRectangle2D.Double(area.getX() + start, area.getY(), end - start, area.getHeight(),
                        round, round);
    }
}
