package com.nikipo.ardupilotoverlay.overlay.style;

import com.nikipo.ardupilotoverlay.overlay.model.UnitSystem;
import com.nikipo.ardupilotoverlay.overlay.WidgetRegistry;
import com.nikipo.ardupilotoverlay.overlay.widget.Attitude;
import com.nikipo.ardupilotoverlay.overlay.widget.MapPosition;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.WidgetRenderer;
import com.nikipo.ardupilotoverlay.telemetry.Route;
import com.nikipo.ardupilotoverlay.telemetry.Telemetry;
import com.nikipo.ardupilotoverlay.telemetry.TelemetryCapability;
import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Instruments must point the right way. */
class DrawingDirectionTest {

    private static StyleInput input(Object value, Map<String, Object> properties) {
        return new StyleInput(value, properties, UnitSystem.METRIC);
    }

    /** A flight of two points: 1 km to the north, then 1 km to the east. */
    private static MapPosition mapPosition(int passed) {
        Telemetry telemetry = new Telemetry();
        telemetry.addPosition(0, 1.0, 1.0);
        telemetry.addPosition(1_000_000, 1.009, 1.0);
        telemetry.addPosition(2_000_000, 1.009, 1.009);
        Route route = telemetry.getRoute();
        return new MapPosition(route, route.x(passed - 1), route.y(passed - 1), passed, 90);
    }

    @Test
    void horizonMovesOppositeToTheAircraft() {
        assertTrue(isSky(new Attitude(0, 0), 0, -60));
        assertFalse(isSky(new Attitude(0, 0), 0, 60));
        assertTrue(isSky(new Attitude(0, 20), 0, 60), "nose up shows more sky");
        assertFalse(isSky(new Attitude(0, -20), 0, -60), "nose down shows more ground");
        assertFalse(isSky(new Attitude(30, 0), 150, -30), "right wing down: ground on the right");
        assertTrue(isSky(new Attitude(30, 0), -150, 30));
    }

    @Test
    void mapShowsTheFlownPathWithNorthUp() {
        Map<String, Object> plain = Map.of("shadow", 0, "route.wholePath", false, "map.start", false,
                "accent", "#ff0000ff", "map.dot", "#0000ffff");
        MapStyle style = new MapStyle(StyleCategory.MINIMAL, "route", "Route", MapLook.wholeFlight(PanelLook.none()));
        BufferedImage start = WidgetRenderer.render(style, input(mapPosition(1), plain), 1920, 1080);
        BufferedImage end = WidgetRenderer.render(style, input(mapPosition(3), plain), 1920, 1080);
        int middle = start.getWidth() / 2;
        int left = 14 + 34;
        int right = start.getWidth() - left;
        assertEquals(0, start.getRGB(left, middle), "nothing flown yet");
        assertEquals(Color.RED.getRGB(), end.getRGB(left, middle), "flew north on the left side");
        assertEquals(Color.RED.getRGB(), end.getRGB(middle, left), "then east along the top");
        assertEquals(Color.BLUE.getRGB(), start.getRGB(left, right), "started at the lower left");
        assertEquals(Color.BLUE.getRGB(), end.getRGB(right, left), "ended at the upper right");
    }

    /** Whether the horizon shows sky at a distance from the middle, without any lines that could be in the way. */
    private static boolean isSky(Attitude attitude, int x, int y) {
        BufferedImage image = WidgetRenderer.render(
                new WidgetRegistry().get(TelemetryCapability.ROLL_PITCH).style("horizon"),
                input(attitude, Map.of("pitchStep", 45, "pitchNumbers", false, "rollScale", false)), 1920, 1080);
        Color color = new Color(image.getRGB(image.getWidth() / 2 + x, image.getHeight() / 2 + y));
        return color.getBlue() > color.getRed();
    }
}
