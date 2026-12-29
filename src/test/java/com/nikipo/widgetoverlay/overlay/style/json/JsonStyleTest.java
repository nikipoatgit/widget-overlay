package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.WidgetRegistry;
import com.nikipo.widgetoverlay.overlay.model.UnitSystem;
import com.nikipo.widgetoverlay.overlay.style.StyleFamily;
import com.nikipo.widgetoverlay.overlay.style.arc.ArcFamily;
import com.nikipo.widgetoverlay.overlay.style.broadcast.BroadcastFamily;
import com.nikipo.widgetoverlay.overlay.style.cards.CardsFamily;
import com.nikipo.widgetoverlay.overlay.style.classic.ClassicFamily;
import com.nikipo.widgetoverlay.overlay.style.cockpit.CockpitFamily;
import com.nikipo.widgetoverlay.overlay.style.glass.GlassFamily;
import com.nikipo.widgetoverlay.overlay.style.hud.HudFamily;
import com.nikipo.widgetoverlay.overlay.style.launch.LaunchFamily;
import com.nikipo.widgetoverlay.overlay.style.minimal.MinimalFamily;
import com.nikipo.widgetoverlay.overlay.style.racing.RacingFamily;
import com.nikipo.widgetoverlay.overlay.widget.Attitude;
import com.nikipo.widgetoverlay.overlay.widget.MapPosition;
import com.nikipo.widgetoverlay.overlay.widget.Position;
import com.nikipo.widgetoverlay.overlay.widget.StyleCategory;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;
import com.nikipo.widgetoverlay.overlay.widget.StyleProperty;
import com.nikipo.widgetoverlay.overlay.widget.StyleProperty.ChoiceProperty;
import com.nikipo.widgetoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.widgetoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.widgetoverlay.overlay.widget.StyleProperty.NumberProperty;
import com.nikipo.widgetoverlay.overlay.widget.StyleProperty.TextProperty;
import com.nikipo.widgetoverlay.overlay.widget.WidgetRenderer;
import com.nikipo.widgetoverlay.overlay.widget.WidgetStyle;
import com.nikipo.widgetoverlay.telemetry.Telemetry;
import com.nikipo.widgetoverlay.telemetry.TelemetryCapability;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Compares every widget file with the Java class that it replaces. Both must offer the same settings and draw
 * the same picture. Pictures of the differences are written to build/style-differences.
 *
 * <p>WIDGET_STYLE=tape,compass ./gradlew test --tests '*JsonStyleTest' checks only these files.
 */
class JsonStyleTest {

    private static final List<StyleFamily> ORIGINALS = List.of(new GlassFamily(), new MinimalFamily(),
            new ArcFamily(), new CardsFamily(), new LaunchFamily(), new BroadcastFamily(), new RacingFamily(),
            new CockpitFamily(), new ClassicFamily(), new HudFamily());
    private static final Path DIFFERENCES = Path.of("build", "style-differences");
    private static final int MOST_PICTURES = 5;
    /** Only every so many pictures are compared, for a quick look while working on a file. */
    private static final int SAMPLE = Integer.parseInt(System.getenv().getOrDefault("WIDGET_SAMPLE", "1"));
    /** Nobody can see this: any number of pixels by so little of 255, from sums that round in another order. */
    private static final int ROUNDING = 2;
    /** Nor this: a few pixels at the edges of letters and lines, each by up to this much. */
    private static final int EDGE_PIXELS = 8;
    private static final int EDGE_DIFFERENCE = 20;

    private final WidgetRegistry registry = new WidgetRegistry();
    private final Queue<String> differences = new ConcurrentLinkedQueue<>();
    private final AtomicInteger compared = new AtomicInteger();
    private final AtomicInteger rounded = new AtomicInteger();

    static List<String> files() throws IOException {
        String only = System.getenv("WIDGET_STYLE");
        try (Stream<Path> files = Files.list(Path.of("src", "main", "resources", "widgets"))) {
            return files.map(file -> file.getFileName().toString().replace(".json", ""))
                    .filter(id -> only == null || List.of(only.split(",")).contains(id)).sorted().toList();
        }
    }

    @ParameterizedTest
    @MethodSource("files")
    void looksLikeTheOriginal(String id) throws IOException {
        for (TelemetryCapability capability : TelemetryCapability.values()) {
            for (WidgetStyle style : registry.get(capability).styles()) {
                if (style.id().equals(id)) {
                    JsonStyle ported = ported(style, capability);
                    WidgetStyle original = ORIGINALS.stream()
                            .flatMap(family -> family.styles(ported.subject).stream())
                            .filter(one -> one.id().equals(id)).findFirst().orElseThrow();
                    compare(capability, original, ported);
                }
            }
        }
        System.out.println(id + ": " + compared + " pictures compared, " + rounded + " not the same in every pixel, "
                + differences.size() + " different");
        assertTrue(compared.get() > 0, "no widget uses " + id);
        assertEquals(List.of(), differences.stream().limit(20).toList(), differences.size() + " differences");
    }

    private static JsonStyle ported(WidgetStyle style, TelemetryCapability capability) {
        assertTrue(style instanceof JsonStyle,
                style.id() + ".json does not list the kind of " + capability + " in \"kinds\"");
        return (JsonStyle) style;
    }

    private void compare(TelemetryCapability capability, WidgetStyle original, WidgetStyle ported) {
        assertEquals(original.name(), ported.name());
        assertEquals(original.category(), ported.category());
        assertEquals(original.properties().stream().map(Object::toString).toList(),
                ported.properties().stream().map(Object::toString).toList(), capability.name());

        List<Map<String, Object>> changes = changes(original);
        List<Object> values = values(capability);
        List<Runnable> pictures = new ArrayList<>();
        for (UnitSystem units : UnitSystem.values()) {
            for (Object value : values) {
                for (Map<String, Object> change : changes) {
                    pictures.add(() -> compare(capability, original, ported, new StyleInput(value, change, units),
                            960, 540));
                }
                // Several sizes of video, upright ones too.
                for (int[] video : new int[][]{{1920, 1080}, {3840, 2160}, {360, 640}}) {
                    pictures.add(() -> compare(capability, original, ported, new StyleInput(value, Map.of(), units),
                            video[0], video[1]));
                }
            }
        }
        IntStream.range(0, pictures.size()).filter(i -> i % SAMPLE == 0).parallel()
                .forEach(i -> pictures.get(i).run());
    }

    private void compare(TelemetryCapability capability, WidgetStyle original, WidgetStyle ported, StyleInput input,
                         int width, int height) {
        String moment = capability + " " + input.value() + " " + input.units() + " " + input.properties() + " "
                + width + "x" + height;
        for (StyleProperty<?> property : original.properties()) {
            StyleProperty<?> same = ported.properties().stream().filter(one -> one.key().equals(property.key()))
                    .findFirst().orElseThrow();
            assertEquals(original.applies(property, input), ported.applies(same, input),
                    "applies " + property.key() + ": " + moment);
        }
        compared.incrementAndGet();
        BufferedImage before = WidgetRenderer.render(original, input, width, height);
        BufferedImage after = WidgetRenderer.render(ported, input, width, height);
        if (before.getWidth() != after.getWidth() || before.getHeight() != after.getHeight()) {
            save(before, after, ported.id());
            differences.add(moment + ": size " + after.getWidth() + "x" + after.getHeight() + " instead of "
                    + before.getWidth() + "x" + before.getHeight());
            return;
        }
        List<BufferedImage> shifted = null;
        int pixels = 0;
        int most = 0;
        for (int y = 0; y < before.getHeight(); y++) {
            for (int x = 0; x < before.getWidth(); x++) {
                int difference = difference(before.getRGB(x, y), after.getRGB(x, y));
                if (difference > 0) {
                    if (shifted == null) {
                        shifted = shifted(original, input, width, height);
                        rounded.incrementAndGet();
                    }
                    for (BufferedImage image : shifted) {
                        difference = Math.min(difference, difference(image.getRGB(x, y), after.getRGB(x, y)));
                    }
                    pixels += difference > ROUNDING ? 1 : 0;
                    most = Math.max(most, difference);
                }
            }
        }
        if (pixels > EDGE_PIXELS || most > EDGE_DIFFERENCE) {
            save(before, after, ported.id());
            differences.add(moment + ": " + pixels + " pixels, by up to " + most + " of 255");
        }
    }

    /**
     * The original, moved by a billionth of a pixel. Where an edge lies exactly between two of the rows in which
     * Java2D samples a pixel, the last digit of a sum decides, and files add up their positions in another order.
     * Only values that the original itself takes on in these pictures are accepted.
     */
    private static List<BufferedImage> shifted(WidgetStyle original, StyleInput input, int width, int height) {
        List<BufferedImage> all = new ArrayList<>();
        for (double x : new double[]{-1e-9, 0, 1e-9}) {
            for (double y : new double[]{-1e-9, 0, 1e-9}) {
                all.add(WidgetRenderer.render(new Shifted(original, x, y), input, width, height));
            }
        }
        return all;
    }

    private record Shifted(WidgetStyle original, double x, double y) implements WidgetStyle {
        @Override
        public String id() {
            return original.id();
        }

        @Override
        public String name() {
            return original.name();
        }

        @Override
        public StyleCategory category() {
            return original.category();
        }

        @Override
        public List<StyleProperty<?>> properties() {
            return original.properties();
        }

        @Override
        public boolean applies(StyleProperty<?> property, StyleInput input) {
            return original.applies(property, input);
        }

        @Override
        public Size size(StyleInput input) {
            return original.size(input);
        }

        @Override
        public void paint(Graphics2D g, StyleInput input) {
            g.translate(x, y);
            original.paint(g, input);
        }
    }

    private static int difference(int one, int other) {
        int most = 0;
        for (int shift = 0; shift < 32; shift += 8) {
            most = Math.max(most, Math.abs((one >>> shift & 0xFF) - (other >>> shift & 0xFF)));
        }
        return most;
    }

    private synchronized void save(BufferedImage before, BufferedImage after, String id) {
        if (differences.size() >= MOST_PICTURES) {
            return;
        }
        try {
            Files.createDirectories(DIFFERENCES);
            File folder = DIFFERENCES.toFile();
            ImageIO.write(before, "png", new File(folder, id + "-" + differences.size() + "-original.png"));
            ImageIO.write(after, "png", new File(folder, id + "-" + differences.size() + "-json.png"));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Every setting on its own, alone and together with each switch and choice that may reveal it. */
    private static List<Map<String, Object>> changes(WidgetStyle style) {
        List<Map<String, Object>> switches = new ArrayList<>(List.of(Map.of()));
        for (StyleProperty<?> property : style.properties()) {
            if (property instanceof FlagProperty || property instanceof ChoiceProperty choice
                    && choice.options().size() < 5) {
                otherValues(property).forEach(value -> switches.add(Map.of(property.key(), value)));
            }
        }
        List<Map<String, Object>> all = new ArrayList<>(switches);
        for (Map<String, Object> one : switches) {
            for (StyleProperty<?> property : style.properties()) {
                for (Object value : otherValues(property)) {
                    if (!one.containsKey(property.key())) {
                        Map<String, Object> both = new HashMap<>(one);
                        both.put(property.key(), value);
                        all.add(both);
                    }
                }
            }
        }
        return all;
    }

    private static List<?> otherValues(StyleProperty<?> property) {
        return switch (property) {
            case NumberProperty number -> Stream.of(number.min(), number.max(),
                    number.defaultValue() + number.step(), (number.min() + number.defaultValue()) / 2)
                    .filter(value -> !value.equals(number.defaultValue())).distinct().toList();
            case ColorProperty color -> List.of("#ff00ff80");
            case FlagProperty flag -> List.of(!flag.defaultValue());
            case ChoiceProperty choice -> choice.options().stream()
                    .filter(option -> !option.equals(choice.defaultValue())).toList();
            case TextProperty text -> List.of("", "m", "°", "A much longer text than usual");
        };
    }

    /** A missing value first, then usual ones, both ends of the scale and beyond, and below zero. */
    private static List<Object> values(TelemetryCapability capability) {
        List<Object> values = new ArrayList<>();
        values.add(null);
        values.addAll(switch (capability) {
            case ROLL_PITCH -> List.of(new Attitude(0, 0), new Attitude(14, 5), new Attitude(-38, -12),
                    new Attitude(175, 80));
            case FLIGHT_MODE -> List.of("AUTO", "RTL", "FBWA");
            case ARMED -> List.of("ARMED", "DISARMED");
            case GPS -> List.of("3D FIX", "NO GPS", "2D FIX");
            case POSITION -> List.of(new Position(19.520851, -73.5), new Position(-9.1, 173.2));
            case MAP -> List.of(mapPosition(200), mapPosition(4));
            case HEADING, WIND_DIRECTION -> List.of(0.0, 3.0, 284.0, 359.8);
            case CLIMB_RATE, VERTICAL_SPEED -> List.of(0.0, 2.4, -6.3, 30.0);
            case BATTERY_VOLTAGE -> List.of(10.1, 10.6, 11.6, 14.0);
            case SATELLITES -> List.of(0, 2, 6, 14);
            default -> List.of(-12.5, 0.0, 12.0, 31.0, 76.4, 1234.5);
        });
        return values;
    }

    /** A flight around a circle with changing speed. */
    private static MapPosition mapPosition(int passed) {
        Telemetry telemetry = new Telemetry();
        for (int i = 0; i < 300; i++) {
            double angle = Math.pow(i / 300.0, 1.3) * 2 * Math.PI;
            telemetry.addPosition(i * 1_000_000L, 1 + 0.002 * Math.sin(angle), 1 + 0.003 * Math.cos(angle));
        }
        var route = telemetry.getRoute();
        return new MapPosition(route, route.x(passed - 1), route.y(passed - 1), passed, 120);
    }
}
