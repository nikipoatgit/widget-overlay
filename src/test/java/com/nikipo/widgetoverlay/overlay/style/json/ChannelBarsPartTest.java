package com.nikipo.widgetoverlay.overlay.style.json;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.nikipo.widgetoverlay.overlay.model.UnitSystem;
import com.nikipo.widgetoverlay.overlay.style.Icon;
import com.nikipo.widgetoverlay.overlay.style.PictureReading;
import com.nikipo.widgetoverlay.overlay.style.Subject;
import com.nikipo.widgetoverlay.overlay.style.Subject.Kind;
import com.nikipo.widgetoverlay.overlay.widget.Channels;
import com.nikipo.widgetoverlay.overlay.widget.Channels.Channel;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;
import com.nikipo.widgetoverlay.overlay.widget.WidgetRenderer;
import com.nikipo.widgetoverlay.overlay.widget.WidgetStyle;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.function.IntPredicate;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Bars of 200 units with a row of 20 for each channel. The filled part is red, the rest blue, and texts are green. */
class ChannelBarsPartTest {

    private static final Subject SUBJECT =
            new Subject(Kind.CHANNELS, new PictureReading("LABEL", Channels.class), Icon.CHANNELS, false);
    private static final IntPredicate FILLED = pixel -> (pixel >> 16 & 255) > 200 && (pixel >> 8 & 255) < 50;
    private static final IntPredicate TEXT = pixel -> (pixel >> 8 & 255) > 150;
    private static final IntPredicate ANY = pixel -> pixel >>> 24 > 100;

    private static final String INSIDE = """
            {"part": "channelBars", "width": 200, "height": 200, "upright": false, "most": 16, "from": 1000,
              "to": 2000, "names": true, "values": false, "gap": 5, "font": "Inter", "textSize": 10,
              "color": "#ff0000ff", "track": "#0000ffff", "textColor": "#00000000"}""";
    private static final String BESIDE = INSIDE.replace("\"gap\": 5",
            "\"gap\": 10, \"beside\": true, \"thickness\": 4").replace("#00000000", "#00ff00ff");

    @ParameterizedTest
    @ValueSource(ints = {1, 6, 14, 16})
    void hasOneRowForEachChannel(int count) throws IOException {
        Channels channels = channels(count, 1500);
        assertBox(200, count * 20 - 5, box(draw(INSIDE, channels), ANY));
        assertBox(count * 20 - 5, 200, box(draw(upright(INSIDE), channels), ANY));
        assertEquals(count, bars(draw(INSIDE, channels)));
    }

    @Test
    void showsNoMoreChannelsThanWanted() throws IOException {
        String three = INSIDE.replace("\"most\": 16", "\"most\": 3");
        assertEquals(3, bars(draw(three, channels(14, 1500))));
        assertEquals(2, bars(draw(three, channels(2, 1500))));
    }

    @Test
    void valuesOutsideTheScaleStayInTheBar() throws IOException {
        assertBox(200, 15, box(draw(INSIDE, channels(1, 2400)), FILLED));
        assertEquals(0, count(draw(INSIDE, channels(1, 700)), FILLED));
        assertBox(50, 15, box(draw(INSIDE, channels(1, 1250)), FILLED));
        assertBox(15, 50, box(draw(upright(INSIDE), channels(1, 1250)), FILLED));
    }

    @Test
    void aChannelWithoutASignalKeepsItsEmptyBar() throws IOException {
        BufferedImage image = draw(INSIDE, new Channels(List.of(new Channel(1, "Roll", 2000),
                new Channel(2, "Pitch", Double.NaN), new Channel(3, "Yaw", 2000))));
        assertBox(200, 55, box(image, ANY));
        assertEquals(2, bars(image));
        assertEquals(0, count(draw(INSIDE, null), FILLED));
        assertBox(200, 315, box(draw(INSIDE, null), ANY));
    }

    /** The bars must not move while the values change. */
    @Test
    void barsKeepTheirPlace() throws IOException {
        String values = BESIDE.replace("\"values\": false", "\"values\": true").replace("#0000ffff", "#ff0000ff");
        for (String bars : List.of(values, upright(values))) {
            int[] usual = box(draw(bars, channels(6, 1500)), FILLED);
            for (double other : new double[]{900, 2222, Double.NaN}) {
                assertBox(usual[0], usual[1], box(draw(bars, channels(6, other)), FILLED));
            }
        }
    }

    @Test
    void textsStayInsideTheWidgetAndBesideTheirBars() throws IOException {
        Channels channels = new Channels(List.of(new Channel(1, "A very long name of a channel that is typed", 2000),
                new Channel(2, "Yaw", 2000)));
        for (String bars : List.of(BESIDE, upright(BESIDE))) {
            BufferedImage image = draw(bars, channels);
            int[] all = box(image, ANY);
            assertTrue(all[0] <= 201 && all[1] <= 201, all[0] + " x " + all[1]);
            assertTrue(count(image, TEXT) > 100);
            int[] filled = box(image, FILLED);
            assertEquals(95, Math.max(filled[0], filled[1]), 2);
        }
    }

    private static String upright(String bars) {
        return bars.replace("\"upright\": false", "\"upright\": true");
    }

    private static Channels channels(int count, double microseconds) {
        return new Channels(IntStream.rangeClosed(1, count)
                .mapToObj(number -> new Channel(number, "CH " + number, microseconds)).toList());
    }

    private static BufferedImage draw(String content, Channels value) throws IOException {
        WidgetStyle style = StyleFile.read("test.json", """
                {"format": 1, "id": "test", "version": 1, "name": "Test", "category": "HUD", "kinds": ["CHANNELS"],
                  "panel": {"shown": false, "color": "#00000000", "round": false, "corners": 0, "padding": 0},
                  "settings": [], "applies": [], "content": %s}
                """.formatted(content).getBytes(UTF_8)).style(SUBJECT);
        return WidgetRenderer.render(style, new StyleInput(value, Map.of("shadow", 0.0), UnitSystem.METRIC),
                1920, 1080);
    }

    private static void assertBox(int width, int height, int[] box) {
        assertEquals(width, box[0], 1.5);
        assertEquals(height, box[1], 1.5);
    }

    /** Width and height of the pixels that suit. */
    private static int[] box(BufferedImage image, IntPredicate test) {
        int[] columns = IntStream.range(0, image.getWidth()).filter(x -> IntStream.range(0, image.getHeight())
                .anyMatch(y -> test.test(image.getRGB(x, y)))).toArray();
        int[] rows = IntStream.range(0, image.getHeight()).filter(y -> IntStream.range(0, image.getWidth())
                .anyMatch(x -> test.test(image.getRGB(x, y)))).toArray();
        return new int[]{columns[columns.length - 1] - columns[0] + 1, rows[rows.length - 1] - rows[0] + 1};
    }

    private static long count(BufferedImage image, IntPredicate test) {
        return IntStream.range(0, image.getWidth() * image.getHeight())
                .filter(i -> test.test(image.getRGB(i % image.getWidth(), i / image.getWidth()))).count();
    }

    /** How many lying bars are filled at their beginning. */
    private static int bars(BufferedImage image) {
        int x = (image.getWidth() - 200) / 2 + 20;
        return (int) IntStream.range(1, image.getHeight()).filter(y -> FILLED.test(image.getRGB(x, y))
                && !FILLED.test(image.getRGB(x, y - 1))).count();
    }
}
