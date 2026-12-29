package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.model.UnitSystem;
import com.nikipo.widgetoverlay.overlay.style.Icon;
import com.nikipo.widgetoverlay.overlay.style.PictureReading;
import com.nikipo.widgetoverlay.overlay.style.Subject;
import com.nikipo.widgetoverlay.overlay.widget.Sticks;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;
import com.nikipo.widgetoverlay.overlay.widget.WidgetRenderer;
import com.nikipo.widgetoverlay.overlay.widget.WidgetStyle;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.Map;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The stick in a widget of 200 x 200 with its middle at 100, 100. */
class StickPartTest {

    private static final Subject STICKS =
            new Subject(Subject.Kind.STICKS, new PictureReading("STICKS", Sticks.class), Icon.STICKS, false);
    private static final int REACH = 80;

    /** Roll and yaw to the right move a stick to the right, more throttle moves it up, and nose up pulls it down. */
    @ParameterizedTest
    @CsvSource({
            "Mode 1, Left, pitch, yaw", "Mode 1, Right, throttle, roll",
            "Mode 2, Left, throttle, yaw", "Mode 2, Right, pitch, roll",
            "Mode 3, Left, pitch, roll", "Mode 3, Right, throttle, yaw",
            "Mode 4, Left, throttle, roll", "Mode 4, Right, pitch, yaw"})
    void everyStickMovesInTheRightDirection(String mode, String side, String upright, String across)
            throws IOException {
        for (String control : new String[]{"roll", "pitch", "throttle", "yaw"}) {
            BufferedImage image = draw(mode, side, "", only(control, 0.5));
            int x = control.equals(across) ? 140 : 100;
            int y = !control.equals(upright) ? 100 : control.equals("pitch") ? 140 : 60;
            assertTrue(drawn(image, x, y), control);
            assertEquals(x == 100 && y == 100, drawn(image, 100, 100), control);
        }
    }

    @Test
    void aLineLeadsFromTheMiddleToTheContent() throws IOException {
        Sticks sticks = new Sticks(1, 1, 0, 0);
        BufferedImage straight = draw("Mode 2", "Right", line(""), sticks);
        assertTrue(drawn(straight, 140, 140));
        assertFalse(drawn(straight, 140, 100));
        BufferedImage alongAxes = draw("Mode 2", "Right", line(", \"alongAxes\": true"), sticks);
        assertFalse(drawn(alongAxes, 140, 140));
        assertTrue(drawn(alongAxes, 140, 100));
        assertTrue(drawn(alongAxes, 100, 140));
        BufferedImage hidden = draw("Mode 2", "Right", line(", \"when\": false"), sticks);
        assertFalse(drawn(hidden, 140, 140));
        assertTrue(drawn(hidden, 180, 180));
    }

    private static Sticks only(String control, double value) {
        return new Sticks(control.equals("roll") ? value : 0, control.equals("pitch") ? value : 0,
                control.equals("throttle") ? value : 0, control.equals("yaw") ? value : 0);
    }

    private static String line(String more) {
        return "\"line\": {\"width\": 6, \"color\": \"#ffffffff\"" + more + "},";
    }

    private static BufferedImage draw(String mode, String side, String line, Sticks sticks) throws IOException {
        WidgetStyle style = StyleFile.read("test.json", """
                {"format": 1, "id": "test", "version": 1, "name": "Test", "category": "HUD", "kinds": ["STICKS"],
                  "panel": {"shown": false, "color": "#00000000", "round": false, "corners": 0, "padding": 0},
                  "settings": [], "applies": [], "content": {"part": "group", "width": 200, "height": 200, "parts": [
                    {"part": "stick", "x": 100, "y": 100, "mode": "%s", "side": "%s", "reach": %d, %s
                      "content": {"part": "group", "parts": [
                        {"part": "ellipse", "x": -5, "y": -5, "width": 10, "height": 10, "color": "#ffffffff"}]}}]}}
                """.formatted(mode, side, REACH, line).getBytes(UTF_8)).style(STICKS);
        return WidgetRenderer.render(style, new StyleInput(sticks, Map.of("shadow", 0.0), UnitSystem.METRIC),
                1920, 1080);
    }

    private static boolean drawn(BufferedImage image, int x, int y) {
        return image.getRGB(x + (image.getWidth() - 200) / 2, y + (image.getHeight() - 200) / 2) >>> 24 > 100;
    }
}
