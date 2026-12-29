package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.WidgetRegistry;
import com.nikipo.widgetoverlay.overlay.model.UnitSystem;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;
import com.nikipo.widgetoverlay.overlay.widget.Target;
import com.nikipo.widgetoverlay.overlay.widget.WidgetRenderer;
import com.nikipo.widgetoverlay.overlay.widget.WidgetStyle;
import com.nikipo.widgetoverlay.telemetry.TelemetryCapability;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The arrow to the next waypoint and the messages of the autopilot. */
class WaypointStyleTest {

    private static final String LONGEST = "EKF3 IMU0 stopped aiding, check the position of the aircraft now";
    /** Only one part is painted in this colour. */
    private static final String MARKED = "#ff00ffff";

    private final WidgetRegistry registry = new WidgetRegistry();

    /** The painted part from its left to its right end, and how many pixels it has on each side of the middle. */
    private record Found(int left, int right, int top, int bottom, int count, double centreX, double centreY) {
        double fromMiddleX() {
            return centreX - (left + right) / 2.0;
        }

        double fromMiddleY() {
            return centreY - (top + bottom) / 2.0;
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"glassWaypoint", "minimalWaypoint", "hudWaypoint"})
    void theArrowTurnsToTheTarget(String id) {
        Found ahead = arrow(id, new Target(480, 0));
        Found right = arrow(id, new Target(480, 90));
        Found left = arrow(id, new Target(480, -90));
        Found behind = arrow(id, new Target(480, 180));
        // The minimal arrow has more pixels at its tip, the others at their wide end.
        int side = id.equals("minimalWaypoint") ? 1 : -1;
        assertTrue(side * ahead.fromMiddleY() < -2, "ahead " + ahead);
        assertTrue(side * behind.fromMiddleY() > 2, "behind " + behind);
        assertTrue(side * right.fromMiddleX() > 2, "right " + right);
        assertTrue(side * left.fromMiddleX() < -2, "left " + left);
        assertEquals(0, arrow(id, null).count, "no arrow without a target");
    }

    @ParameterizedTest
    @ValueSource(strings = {"glassWaypoint", "minimalWaypoint", "hudWaypoint"})
    void eachSwitchHidesItsPart(String id) {
        Target target = new Target(480, 35);
        assertEquals(0, find(id, target, Map.of("accent", MARKED, "waypoint.arrow", false)).count);
        String text = id.startsWith("hud") ? "hudColor" : "textColor";
        Map<String, Object> onlyText = Map.of(text, MARKED, "waypoint.arrow", false, "showLabel", false);
        assertTrue(find(id, target, onlyText).count > 100);
        WidgetStyle style = registry.get(TelemetryCapability.WAYPOINT).style(id);
        assertTrue(offers(style, "decimals", Map.of()));
        assertFalse(offers(style, "decimals", Map.of("waypoint.distance", false)));
        assertFalse(offers(style, "accent", Map.of("waypoint.arrow", false)));
        BufferedImage near = draw(id, new Target(100, 35), Map.of("waypoint.distance", false));
        BufferedImage far = draw(id, new Target(900, 35), Map.of("waypoint.distance", false));
        assertTrue(samePicture(near, far), "no distance");
        assertTrue(find(id, target, Map.of("accent", MARKED, "waypoint.distance", false)).count > 100);
    }

    @ParameterizedTest
    @ValueSource(strings = {"glassMessage", "minimalMessage", "hudMessage"})
    void aLongMessageStaysInsideAndReadable(String id) {
        assertEquals(64, LONGEST.length());
        String color = id.startsWith("hud") ? "hudColor" : "textColor";
        Map<String, Object> marked = new HashMap<>(Map.of(color, MARKED, "showLabel", false));
        if (id.startsWith("hud")) {
            // The brackets have the colour of the text. Outside, they would hide that it is too long.
            marked.put("lineWidth", 1.0);
        }
        Found text = find(id, LONGEST, marked);
        BufferedImage image = draw(id, LONGEST, marked);
        assertTrue(text.left >= 14 && text.right <= image.getWidth() - 14, text + " in " + image.getWidth());
        assertTrue(image.getWidth() < 1200, "takes " + image.getWidth());
        Found narrow = find(id, LONGEST, with(marked, id + ".width", 500.0));
        assertTrue(narrow.right - narrow.left < text.right - text.left - 200);
        assertTrue(text.bottom - text.top >= 18, "letters are too small: " + text);
    }

    @ParameterizedTest
    @ValueSource(strings = {"glassMessage", "minimalMessage", "hudMessage"})
    void aMissingMessageIsShownAsDashes(String id) {
        assertTrue(samePicture(draw(id, null, Map.of()), draw(id, "--", Map.of())));
        assertFalse(samePicture(draw(id, null, Map.of()), draw(id, "Throttle armed", Map.of())));
    }

    private static Map<String, Object> with(Map<String, Object> properties, String key, Object value) {
        Map<String, Object> all = new HashMap<>(properties);
        all.put(key, value);
        return all;
    }

    private boolean offers(WidgetStyle style, String key, Map<String, Object> properties) {
        StyleInput input = new StyleInput(new Target(480, 35), properties, UnitSystem.METRIC);
        return style.applies(style.properties().stream().filter(one -> one.key().equals(key)).findFirst().orElseThrow(),
                input);
    }

    private Found arrow(String id, Target target) {
        return find(id, target, Map.of("accent", MARKED));
    }

    private BufferedImage draw(String id, Object value, Map<String, Object> properties) {
        TelemetryCapability capability =
                id.endsWith("Message") ? TelemetryCapability.MESSAGE : TelemetryCapability.WAYPOINT;
        return WidgetRenderer.render(registry.get(capability).style(id),
                new StyleInput(value, with(properties, "shadow", 0.0), UnitSystem.METRIC), 1920, 1080);
    }

    private static boolean samePicture(BufferedImage one, BufferedImage other) {
        if (one.getWidth() != other.getWidth() || one.getHeight() != other.getHeight()) {
            return false;
        }
        for (int y = 0; y < one.getHeight(); y++) {
            for (int x = 0; x < one.getWidth(); x++) {
                if (one.getRGB(x, y) != other.getRGB(x, y)) {
                    return false;
                }
            }
        }
        return true;
    }

    private Found find(String id, Object value, Map<String, Object> properties) {
        BufferedImage image = draw(id, value, properties);
        int left = image.getWidth();
        int right = -1;
        int top = image.getHeight();
        int bottom = -1;
        int count = 0;
        double sumX = 0;
        double sumY = 0;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int pixel = image.getRGB(x, y);
                int green = pixel >> 8 & 0xFF;
                if (pixel >>> 24 > 200 && (pixel >> 16 & 0xFF) > green + 150 && (pixel & 0xFF) > green + 150) {
                    left = Math.min(left, x);
                    right = Math.max(right, x);
                    top = Math.min(top, y);
                    bottom = Math.max(bottom, y);
                    sumX += x;
                    sumY += y;
                    count++;
                }
            }
        }
        return new Found(left, right, top, bottom, count, sumX / count, sumY / count);
    }
}
