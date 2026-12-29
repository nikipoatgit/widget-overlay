package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.style.Drawing;
import com.nikipo.widgetoverlay.overlay.widget.MapPosition;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;
import com.nikipo.widgetoverlay.telemetry.Route;

/** How much of the route of a map is flown. */
final class RouteProgress {

    private RouteProgress() {
    }

    /** From 0 to 1, or NaN without a position. */
    static double fraction(StyleInput input) {
        return input.value() instanceof MapPosition position
                ? Drawing.fraction(flown(position), 0, length(position.route(), position.route().size())) : Double.NaN;
    }

    /** Distance in metres along the path up to the aircraft. */
    static double flown(MapPosition position) {
        Route route = position.route();
        int last = position.passed() - 1;
        return last < 0 ? 0 : length(route, last + 1)
                + Math.hypot(position.x() - route.x(last), position.y() - route.y(last));
    }

    private static double length(Route route, int points) {
        double length = 0;
        for (int i = 1; i < points; i++) {
            length += Math.hypot(route.x(i) - route.x(i - 1), route.y(i) - route.y(i - 1));
        }
        return length;
    }
}
