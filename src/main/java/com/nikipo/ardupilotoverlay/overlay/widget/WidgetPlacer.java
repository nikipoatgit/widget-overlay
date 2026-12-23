package com.nikipo.ardupilotoverlay.overlay.widget;

import com.nikipo.ardupilotoverlay.overlay.model.WidgetInstance;

import java.awt.geom.Rectangle2D;
import java.util.List;
import java.util.function.Function;

/**
 * Finds the place of a new widget. It goes to its usual position. If that is
 * taken, widgets at the upper and lower edge line up in a row, and all others
 * stack above each other, or move aside when there is no room.
 */
public final class WidgetPlacer {

    private static final double STEP = 0.01;
    /** How far widgets may move sideways. */
    private static final double MAX_ACROSS = 0.45;
    /** Widgets that cover more of the video than this, such as a HUD, may have others on top. */
    private static final double BACKDROP = 0.2;

    private WidgetPlacer() {
    }

    /** @param sizes the size of a widget on a video surface of the given size */
    public static void place(WidgetInstance widget, WidgetType type, List<WidgetInstance> others,
                             Function<WidgetInstance, WidgetStyle.Size> sizes, double width, double height) {
        List<Rectangle2D> taken = others.stream()
                .map(other -> area(other, sizes.apply(other), width, height))
                .filter(area -> area.getWidth() * area.getHeight() < BACKDROP * width * height)
                .toList();
        WidgetStyle.Size size = sizes.apply(widget);
        // Rows fill sideways first, columns up or down first.
        boolean inRow = type.y() < 0.1 || type.y() > 0.9;
        int along = (int) Math.round((inRow ? MAX_ACROSS : 1) / STEP);
        int aside = (int) Math.round((inRow ? 1 : MAX_ACROSS) / STEP);
        for (int second = 0; second <= aside; second++) {
            for (int first = 0; first <= along; first++) {
                double across = STEP * (inRow ? first : second);
                double down = STEP * (inRow ? second : first);
                // Always from the edge towards the middle; widgets in the middle may move to both sides.
                double y = type.y() > 0.5 ? type.y() - down : type.y() + down;
                double[] places = type.x() > 0.5 ? new double[]{type.x() - across}
                        : type.x() < 0.5 ? new double[]{type.x() + across}
                                : new double[]{type.x() - across, type.x() + across};
                for (double x : places) {
                    widget.setX(x);
                    widget.setY(y);
                    Rectangle2D area = area(widget, size, width, height);
                    if (y >= 0 && y <= 1 && taken.stream().noneMatch(area::intersects)) {
                        return;
                    }
                }
            }
        }
        widget.setX(type.x());
        widget.setY(type.y());
    }

    private static Rectangle2D area(WidgetInstance widget, WidgetStyle.Size size, double width, double height) {
        return new Rectangle2D.Double(Placement.start(widget.getX(), size.width(), width),
                Placement.start(widget.getY(), size.height(), height),
                size.width(), size.height());
    }
}
