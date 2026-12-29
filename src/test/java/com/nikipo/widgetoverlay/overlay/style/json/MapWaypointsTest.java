package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.WidgetRegistry;
import com.nikipo.widgetoverlay.overlay.model.UnitSystem;
import com.nikipo.widgetoverlay.overlay.widget.MapPosition;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;
import com.nikipo.widgetoverlay.overlay.widget.StyleProperty;
import com.nikipo.widgetoverlay.overlay.widget.WidgetRenderer;
import com.nikipo.widgetoverlay.overlay.widget.WidgetStyle;
import com.nikipo.widgetoverlay.telemetry.Route;
import com.nikipo.widgetoverlay.telemetry.Telemetry;
import com.nikipo.widgetoverlay.telemetry.TelemetryCapability;
import com.nikipo.widgetoverlay.telemetry.Waypoint;
import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The waypoints of the mission in all styles of the map. */
class MapWaypointsTest {

    private static final int RED = 0xffff0000;
    private static final Waypoint INSIDE = new Waypoint(1, 1.001, 1.001);
    private static final Waypoint FAR_NORTH = new Waypoint(2, 1.02, 1.001);

    private final List<WidgetStyle> styles = new WidgetRegistry().get(TelemetryCapability.MAP).styles();

    /** Flies a square with sides of about 220 metres. */
    private static MapPosition flight(Waypoint... waypoints) {
        Telemetry telemetry = new Telemetry();
        double[][] corners = {{1, 1}, {1.002, 1}, {1.002, 1.002}, {1, 1.002}};
        for (int i = 0; i < corners.length; i++) {
            telemetry.addPosition(i * 1_000_000L, corners[i][0], corners[i][1]);
        }
        telemetry.setWaypoints(List.of(waypoints));
        Route route = telemetry.getRoute();
        return new MapPosition(route, route.x(2), route.y(2), 3, 90);
    }

    private static int[] draw(WidgetStyle style, MapPosition position, Map<String, Object> properties) {
        BufferedImage image = WidgetRenderer.render(style, input(position, properties), 1920, 1080);
        return image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth());
    }

    private static StyleInput input(MapPosition position, Map<String, Object> properties) {
        return new StyleInput(position, properties, UnitSystem.METRIC);
    }

    private static StyleProperty<?> setting(WidgetStyle style) {
        return style.properties().stream().filter(property -> property.key().equals("map.waypoints"))
                .findFirst().orElseThrow(() -> new AssertionError(style.id()));
    }

    @Test
    void waypointsAreOnlyShownWhenWanted() {
        assertEquals(23, styles.size());
        for (WidgetStyle style : styles) {
            int[] without = draw(style, flight(), Map.of());
            assertArrayEquals(without, draw(style, flight(INSIDE, FAR_NORTH), Map.of()), style.id());
            assertArrayEquals(without, draw(style, flight(), Map.of("map.waypoints", true)), style.id());
            assertFalse(Arrays.equals(without,
                    draw(style, flight(INSIDE, FAR_NORTH), Map.of("map.waypoints", true))), style.id());
        }
    }

    @Test
    void theSettingIsOfferedOnlyWithWaypoints() {
        for (WidgetStyle style : styles) {
            StyleProperty<?> setting = setting(style);
            assertEquals(false, setting.defaultValue(), style.id());
            assertTrue(style.applies(setting, input(flight(INSIDE), Map.of())), style.id());
            assertFalse(style.applies(setting, input(flight(), Map.of())), style.id());
            assertFalse(style.applies(setting, input(null, Map.of())), style.id());
        }
    }

    @Test
    void theWholeFlightContainsWaypointsOutsideThePath() {
        // Without the aircraft symbol, all that is red are the waypoints.
        WidgetStyle style = styles.stream().filter(map -> map.id().equals("map")).findFirst().orElseThrow();
        Map<String, Object> properties = Map.of("map.waypoints", true, "map.dot", "#ff0000ff", "map.north", false,
                "map.scaleBar", false, "map.start", false, "map.wholePath", false, "shadow", 0.0);
        BufferedImage image = WidgetRenderer.render(style, input(flight(INSIDE, FAR_NORTH), properties), 1920, 1080);
        int top = image.getHeight();
        int bottom = 0;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                if (image.getRGB(x, y) == RED) {
                    top = Math.min(top, y);
                    bottom = Math.max(bottom, y);
                }
            }
        }
        // The widget is 340 high and has some free space around it.
        double free = (image.getHeight() - 340) / 2.0;
        // The number is above the northern waypoint, which is 34 units below the edge.
        assertEquals(10, top - free, 2);
        assertTrue(bottom - free > 270, "the flight is at the lower edge");
    }
}
