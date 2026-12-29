package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.model.UnitSystem;
import com.nikipo.widgetoverlay.overlay.style.AttitudeReading;
import com.nikipo.widgetoverlay.overlay.style.Icon;
import com.nikipo.widgetoverlay.overlay.style.NumberReading;
import com.nikipo.widgetoverlay.overlay.style.PictureReading;
import com.nikipo.widgetoverlay.overlay.style.Subject;
import com.nikipo.widgetoverlay.overlay.style.Subject.Kind;
import com.nikipo.widgetoverlay.overlay.widget.Attitude;
import com.nikipo.widgetoverlay.overlay.widget.Channels;
import com.nikipo.widgetoverlay.overlay.widget.Channels.Channel;
import com.nikipo.widgetoverlay.overlay.widget.Sticks;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;
import com.nikipo.widgetoverlay.overlay.widget.StyleProperty;
import com.nikipo.widgetoverlay.overlay.widget.Surfaces;
import com.nikipo.widgetoverlay.overlay.widget.Target;
import com.nikipo.widgetoverlay.overlay.widget.WidgetRenderer;
import com.nikipo.widgetoverlay.overlay.widget.WidgetStyle;
import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.List;
import java.util.Map;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The parts for sticks, channels, surfaces, targets and the wanted attitude, in small widgets of 200 x 200. */
class FlightPartsTest {

    private static final Subject STICKS = subject(Kind.STICKS, Sticks.class);
    private static final Subject CHANNELS = subject(Kind.CHANNELS, Channels.class);
    private static final Subject SURFACES = subject(Kind.SURFACES, Surfaces.class);
    private static final Subject ATTITUDE = new Subject(Kind.ATTITUDE, new AttitudeReading(), Icon.ATTITUDE, false);
    private static final Subject WAYPOINT =
            new Subject(Kind.WAYPOINT, new NumberReading("WAYPOINT", "m", 0), Icon.WAYPOINT, false);
    private static final String DOT = """
            {"part": "group", "parts": [
              {"part": "ellipse", "x": -5, "y": -5, "width": 10, "height": 10, "color": "#ffffffff"}]}""";

    private static Subject subject(Kind kind, Class<?> value) {
        return new Subject(kind, new PictureReading("LABEL", value), Icon.STICKS, false);
    }

    @Test
    void aStickMovesItsContent() throws IOException {
        String right = middle("""
                {"part": "stick", "side": "Right", "mode": "Mode 2", "reach": 80, "content": %s}""".formatted(DOT));
        assertPlace(140, 60, centre(STICKS, right, new Sticks(0.5, -0.5, 0, 0)));
        assertPlace(100, 180, centre(STICKS, right, new Sticks(0, 1, 0, 0)));
        String left = right.replace("Right", "Left");
        assertPlace(180, 20, centre(STICKS, left, new Sticks(0, 0, 1, 1)));
        assertPlace(180, 20, centre(STICKS, left.replace("Mode 2", "Mode 4"), new Sticks(1, 0, 1, 0)));
        assertNull(centre(STICKS, right, null));
        assertNull(centre(STICKS, right, new Sticks(Double.NaN, 0, 0, 0)));
        assertRefused(CHANNELS, right);
    }

    @Test
    void aBarIsFilledUpToItsChannel() throws IOException {
        String bars = """
                {"part": "channelBars", "width": 200, "height": 200, "upright": false, "most": 16, "from": 1000,
                  "to": 2000, "names": true, "values": false, "gap": 0, "font": "Inter", "textSize": 10,
                  "color": "#ffffffff", "track": "#00000000", "textColor": "#00000000"}""";
        assertPlace(50, 100, centre(CHANNELS, bars, new Channels(List.of(new Channel(4, "Yaw", 1500)))));
        assertPlace(100, 150, centre(CHANNELS, bars.replace("\"upright\": false", "\"upright\": true"),
                new Channels(List.of(new Channel(4, "Yaw", 1500)))));
        assertNull(centre(CHANNELS, bars, null));
        assertNull(centre(CHANNELS, bars, new Channels(List.of(new Channel(4, "Yaw", Double.NaN)))));
        assertRefused(STICKS, bars);
    }

    @Test
    void theWantedAttitudeIsSeenFromThePresentOne() throws IOException {
        String mark = middle("""
                {"part": "wantedAttitude", "height": 200, "range": 40, "width": 60, "reach": 60, "lineWidth": 6,
                  "color": "#ffffffff"}""");
        assertPlace(100, 100, centre(ATTITUDE, mark, new Attitude(25, 5, 25, 5)));
        assertPlace(100, 75, centre(ATTITUDE, mark, new Attitude(0, 5, 0, 10)));
        assertPlace(100, 40, centre(ATTITUDE, mark, new Attitude(0, 0, 0, 80)));
        assertNull(centre(ATTITUDE, mark, new Attitude(25, 5)));
        assertNull(centre(ATTITUDE, mark, null));
        assertRefused(STICKS, mark);
    }

    @Test
    void surfacesAndTargetsMoveParts() throws IOException {
        String moved = middle("""
                {"part": "moved", "down": {"by": "ELEVATOR", "distance": -80, "per": 1}, "content": %s}"""
                .formatted(DOT));
        assertPlace(100, 60, centre(SURFACES, moved, new Surfaces(0, 0.5, 0, 0)));
        assertPlace(100, 60, centre(SURFACES, moved.replace("ELEVATOR", "FLAP"), new Surfaces(0, 0, 0, 0.5)));
        assertNull(centre(SURFACES, moved, null));
        assertRefused(ATTITUDE, moved);

        String target = moved.replace("ELEVATOR", "TARGET").replace("\"per\": 1", "\"per\": 180");
        assertPlace(100, 60, centre(WAYPOINT, target, new Target(10, 90)));
        assertRefused(SURFACES, target);
    }

    @Test
    void settingsCanDependOnWhetherTheLogHasTheData() throws IOException {
        String rule = """
                {"when": {"value": "HAS_WANTED"}, "settings": ["wantedAttitude"]}""";
        WidgetStyle style = style(ATTITUDE, DOT, """
                {"key": "wantedAttitude", "type": "flag", "label": "Wanted", "default": false, "section": "DETAILS"}""",
                rule);
        StyleProperty<?> setting = style.properties().stream()
                .filter(property -> property.key().equals("wantedAttitude")).findFirst().orElseThrow();
        assertTrue(style.applies(setting, input(new Attitude(1, 2, 3, 4))));
        assertFalse(style.applies(setting, input(new Attitude(1, 2))));
        assertFalse(style.applies(setting, input(null)));
    }

    /** Puts a part that is drawn around a point into the middle of the widget. */
    private static String middle(String part) {
        return """
                {"part": "group", "width": 200, "height": 200, "parts": [{"part": "group", "x": 100, "y": 100,
                  "parts": [%s]}]}""".formatted(part);
    }

    private static WidgetStyle style(Subject subject, String content, String setting, String rule)
            throws IOException {
        return StyleFile.read("test.json", """
                {"format": 1, "id": "test", "version": 1, "name": "Test", "category": "HUD", "kinds": ["%s"],
                  "panel": {"shown": false, "color": "#00000000", "round": false, "corners": 0, "padding": 0},
                  "settings": [%s], "applies": [%s], "content": %s}
                """.formatted(subject.kind(), setting, rule, content).getBytes(UTF_8)).style(subject);
    }

    private static StyleInput input(Object value) {
        return new StyleInput(value, Map.of("shadow", 0.0), UnitSystem.METRIC);
    }

    private static void assertRefused(Subject subject, String content) {
        assertThrows(IllegalArgumentException.class, () -> style(subject, content, "", ""));
    }

    private static void assertPlace(double x, double y, double[] place) {
        assertEquals(x, place[0], 1.5);
        assertEquals(y, place[1], 1.5);
    }

    /** The middle of what is drawn, or null if there is nothing. */
    private static double[] centre(Subject subject, String content, Object value) throws IOException {
        WidgetStyle style = style(subject, content, "", "");
        BufferedImage image = WidgetRenderer.render(style, input(value), 1920, 1080);
        double left = (image.getWidth() - 200) / 2.0;
        double top = (image.getHeight() - 200) / 2.0;
        int minX = Integer.MAX_VALUE;
        int minY = Integer.MAX_VALUE;
        int maxX = -1;
        int maxY = -1;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                if (image.getRGB(x, y) >>> 24 > 100) {
                    minX = Math.min(minX, x);
                    maxX = Math.max(maxX, x);
                    minY = Math.min(minY, y);
                    maxY = Math.max(maxY, y);
                }
            }
        }
        return maxX < 0 ? null : new double[]{(minX + maxX + 1) / 2.0 - left, (minY + maxY + 1) / 2.0 - top};
    }
}
