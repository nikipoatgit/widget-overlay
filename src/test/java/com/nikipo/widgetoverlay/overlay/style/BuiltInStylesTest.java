package com.nikipo.widgetoverlay.overlay.style;

import com.nikipo.widgetoverlay.overlay.WidgetRegistry;
import com.nikipo.widgetoverlay.overlay.model.UnitSystem;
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
import com.nikipo.widgetoverlay.overlay.widget.WidgetType;
import com.nikipo.widgetoverlay.telemetry.Route;
import com.nikipo.widgetoverlay.telemetry.Telemetry;
import com.nikipo.widgetoverlay.telemetry.TelemetryCapability;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

/** Rules that every style of every category must follow. */
class BuiltInStylesTest {

    private static final Telemetry ROUTE = circle();

    private final WidgetRegistry registry = new WidgetRegistry();

    private static StyleInput input(Object value, Map<String, Object> properties) {
        return new StyleInput(value, properties, UnitSystem.METRIC);
    }

    /** Values that together make every setting visible, the usual one first. */
    private static List<Object> values(TelemetryCapability capability) {
        return switch (capability) {
            case ROLL_PITCH -> List.of(new Attitude(14, 5), new Attitude(-38, -12));
            case FLIGHT_MODE -> List.of("AUTO", "RTL", "FBWA");
            case ARMED -> List.of("ARMED", "DISARMED");
            case GPS -> List.of("3D FIX", "NO GPS", "2D FIX");
            case POSITION -> List.of(new Position(19.520851, -73.5), new Position(-9.1, 173.2));
            case MAP -> List.of(mapPosition(200), mapPosition(4));
            case HEADING, WIND_DIRECTION -> List.of(284.0, 3.0);
            case CLIMB_RATE, VERTICAL_SPEED -> List.of(2.4, -6.3);
            case BATTERY_VOLTAGE -> List.of(11.6, 10.6, 10.1);
            case SATELLITES -> List.of(14, 6, 2);
            default -> List.of(76.0, 31.0, 12.0);
        };
    }

    /** A flight around a circle with changing speed. */
    private static MapPosition mapPosition(int passed) {
        Route route = ROUTE.getRoute();
        return new MapPosition(route, route.x(passed - 1), route.y(passed - 1), passed, 120);
    }

    private static Telemetry circle() {
        Telemetry telemetry = new Telemetry();
        for (int i = 0; i < 300; i++) {
            double angle = Math.pow(i / 300.0, 1.3) * 2 * Math.PI;
            telemetry.addPosition(i * 1_000_000L, 1 + 0.002 * Math.sin(angle), 1 + 0.003 * Math.cos(angle));
        }
        return telemetry;
    }

    private List<WidgetStyle> styles(TelemetryCapability capability, StyleCategory category) {
        return registry.get(capability).styles().stream().filter(style -> style.category() == category).toList();
    }

    @ParameterizedTest
    @EnumSource(StyleCategory.class)
    void everyWidgetHasAStyleInEveryCategory(StyleCategory category) {
        Set<String> all = new HashSet<>();
        for (TelemetryCapability capability : TelemetryCapability.values()) {
            WidgetType type = registry.get(capability);
            assertEquals(category, type.firstStyle(category).category(), capability.name());
            styles(capability, category).forEach(style -> all.add(style.id()));
        }
        assertTrue(all.size() >= 4, "only " + all);
    }

    @ParameterizedTest
    @EnumSource(TelemetryCapability.class)
    void stylesAndTheirSettingsAreWellDefined(TelemetryCapability capability) {
        Set<String> ids = new HashSet<>();
        Map<String, Class<?>> kinds = new HashMap<>();
        for (WidgetStyle style : registry.get(capability).styles()) {
            assertTrue(ids.add(style.id()), "duplicate style " + style.id());
            Set<String> keys = new HashSet<>();
            for (StyleProperty<?> property : style.properties()) {
                assertTrue(keys.add(property.key()), style.id() + ": duplicate property " + property.key());
                assertEquals(property.defaultValue(), property.read(property.defaultValue()), property.key());
                assertEquals(property.defaultValue(), property.read(new Object()), "unusable value");
                Class<?> kind = kinds.putIfAbsent(property.key(), property.getClass());
                assertTrue(kind == null || kind == property.getClass(), "shared key " + property.key());
            }
        }
    }

    @ParameterizedTest
    @EnumSource(TelemetryCapability.class)
    void everyNumberHasItsOwnMultiplierAndOffset(TelemetryCapability capability) {
        List<String> expected = switch (values(capability).getFirst()) {
            case Attitude attitude -> List.of("rollMultiplier", "rollOffset", "pitchMultiplier", "pitchOffset");
            case Position position -> List.of("latitudeMultiplier", "latitudeOffset",
                    "longitudeMultiplier", "longitudeOffset");
            case Number number -> List.of("scale", "offset");
            default -> List.of();
        };
        for (WidgetStyle style : registry.get(capability).styles()) {
            List<String> keys = style.properties().stream().map(StyleProperty::key).toList();
            assertTrue(keys.containsAll(expected), style.id());
        }
    }

    @ParameterizedTest
    @EnumSource(TelemetryCapability.class)
    void everyStyleDrawsWithAndWithoutAValue(TelemetryCapability capability) {
        List<Object> shown = new ArrayList<>(values(capability));
        shown.add(null);
        shown.add(Double.NaN);
        for (WidgetStyle style : registry.get(capability).styles()) {
            for (Object value : shown) {
                BufferedImage image = draw(style, value, Map.of());
                assertTrue(Arrays.stream(pixels(image)).anyMatch(pixel -> pixel != 0), style.id() + " " + value);
                assertEquals(new WidgetStyle.Size(image.getWidth(), image.getHeight()),
                        WidgetRenderer.size(style, input(value, Map.of()), 960, 540), style.id());
            }
        }
    }

    /** Settings are typed in one at a time, so a scale may be empty, turned around or huge for a moment. */
    @ParameterizedTest
    @EnumSource(TelemetryCapability.class)
    void survivesUnusualSettings(TelemetryCapability capability) {
        for (WidgetStyle style : registry.get(capability).styles()) {
            for (StyleProperty<?> property : style.properties()) {
                if (property instanceof NumberProperty number) {
                    for (double extreme : new double[]{number.min(), number.max(), 0}) {
                        for (Object value : values(capability).subList(0, 2)) {
                            assertTimeoutPreemptively(java.time.Duration.ofSeconds(5),
                                    () -> draw(style, value, Map.of(number.key(), extreme)),
                                    style.id() + " " + number.key() + " " + extreme);
                        }
                    }
                }
            }
        }
    }

    @ParameterizedTest
    @EnumSource(value = TelemetryCapability.class, names = {"ROLL_PITCH", "GPS", "FLIGHT_MODE", "GROUND_SPEED",
            "CLIMB_RATE", "BATTERY_REMAINING", "SATELLITES", "HEADING", "WIND_DIRECTION", "HOME", "POSITION", "MAP"})
    void everyOfferedSettingChangesThePicture(TelemetryCapability capability) {
        // Flight modes are never good or bad, and a GPS state is never automatic, so these are checked together.
        List<TelemetryCapability> related = capability == TelemetryCapability.GPS
                || capability == TelemetryCapability.FLIGHT_MODE
                        ? List.of(TelemetryCapability.GPS, TelemetryCapability.FLIGHT_MODE) : List.of(capability);
        Set<String> useless = new TreeSet<>();
        for (WidgetStyle style : registry.get(capability).styles()) {
            for (StyleProperty<?> property : style.properties()) {
                boolean offered = style.applies(property, input(values(capability).getFirst(), Map.of()));
                if (offered && related.stream().noneMatch(other -> hasEffect(other, style.id(), property.key()))) {
                    useless.add(style.id() + ": " + property.key());
                }
            }
        }
        assertEquals(Set.of(), useless);
    }

    /** Every colour has its own opacity in the properties panel. At 0 % nothing of the colour may be left. */
    @ParameterizedTest
    @EnumSource(TelemetryCapability.class)
    void invisibleColoursLeaveNothing(TelemetryCapability capability) {
        Set<String> visible = new TreeSet<>();
        for (WidgetStyle style : registry.get(capability).styles()) {
            for (StyleProperty<?> property : style.properties()) {
                if (property instanceof ColorProperty) {
                    for (Object value : values(capability)) {
                        if (!Arrays.equals(pixels(draw(style, value, Map.of(property.key(), "#ff00ff00"))),
                                pixels(draw(style, value, Map.of(property.key(), "#00ff0000"))))) {
                            visible.add(style.id() + ": " + property.key());
                        }
                    }
                }
            }
        }
        assertEquals(Set.of(), visible);
    }

    /** A mirrored map or horizon would show something that did not happen. */
    @Test
    void picturesOfDirectionsCannotBeFlipped() {
        List<WidgetStyle> styles = new ArrayList<>(registry.get(TelemetryCapability.MAP).styles());
        // All others show roll and pitch as text, or as a dot in a target.
        Set<String> texts = Set.of("arcText", "classicText", "hudText", "icon", "launchRow", "minimal", "racingBall",
                "racingText", "readout", "text");
        registry.get(TelemetryCapability.ROLL_PITCH).styles().stream()
                .filter(style -> !texts.contains(style.id())).forEach(styles::add);
        for (WidgetStyle style : styles) {
            assertFalse(style.applies(WidgetStyle.FLIPPED, input(null, Map.of())), style.id());
        }
    }

    /** The number and the scale beside it must show the same direction. */
    @ParameterizedTest
    @EnumSource(value = TelemetryCapability.class, names = {"HEADING", "WIND_DIRECTION"})
    void correctedDirectionsLookLikeMeasuredOnes(TelemetryCapability capability) {
        for (WidgetStyle style : registry.get(capability).styles()) {
            assertArrayEquals(pixels(draw(style, 5.0, Map.of())),
                    pixels(draw(style, 355.0, Map.of("offset", 10.0))), style.id());
        }
    }

    @Test
    void pitchNumbersStayWhenTheWidgetIsRotated() {
        Set<String> missing = new TreeSet<>();
        for (WidgetStyle style : registry.get(TelemetryCapability.ROLL_PITCH).styles()) {
            if (style.properties().contains(AttitudeDrawing.PITCH_NUMBERS) && pitchNumbersShow(style, 0)) {
                for (double rotation : new double[]{90, 180}) {
                    if (!pitchNumbersShow(style, rotation)) {
                        missing.add(style.id() + " " + rotation);
                    }
                }
            }
        }
        assertEquals(Set.of(), missing);
    }

    private static boolean pitchNumbersShow(WidgetStyle style, double rotation) {
        Attitude level = new Attitude(0, 0);
        return !Arrays.equals(pixels(draw(style, level, Map.of("rotation", rotation, "pitchNumbers", true))),
                pixels(draw(style, level, Map.of("rotation", rotation, "pitchNumbers", false))));
    }

    /** With little room the text gets smaller, but it must not vanish or turn upside down. */
    @Test
    void textStaysReadableWithLittleRoom() {
        WidgetStyle card = registry.get(TelemetryCapability.FLIGHT_MODE).style("cardState");
        WidgetStyle line = registry.get(TelemetryCapability.WIND_SPEED).style("cockpitData");
        assertTrue(difference(card, "AUTO", "LOITER", Map.of("cardState.badgeSize", 90.0)) > 40);
        assertTrue(difference(line, 12.0, 88.8, Map.of("cockpitData.width", 120.0)) > 40);
    }

    /** How many pixels change with the value. */
    private static long difference(WidgetStyle style, Object value, Object other, Map<String, Object> properties) {
        int[] before = pixels(draw(style, value, properties));
        int[] after = pixels(draw(style, other, properties));
        assertEquals(before.length, after.length, style.id());
        return IntStream.range(0, before.length).filter(i -> before[i] != after[i]).count();
    }

    private boolean hasEffect(TelemetryCapability capability, String styleId, String key) {
        WidgetStyle style = registry.get(capability).style(styleId);
        StyleProperty<?> property =
                style.properties().stream().filter(one -> one.key().equals(key)).findFirst().orElseThrow();
        for (Object value : values(capability)) {
            int[] before = pixels(draw(style, value, Map.of()));
            for (Object other : otherValues(property)) {
                if (!Arrays.equals(before, pixels(draw(style, value, Map.of(key, other))))) {
                    return true;
                }
            }
        }
        return false;
    }

    private static List<?> otherValues(StyleProperty<?> property) {
        return switch (property) {
            case NumberProperty number -> List.of(
                    Math.min(number.max(), number.defaultValue() + 4 * number.step()),
                    Math.max(number.min(), number.defaultValue() - 4 * number.step()),
                    Math.min(number.max(), number.defaultValue() * 2 + 1),
                    (number.min() + number.defaultValue()) / 2, number.max());
            case ColorProperty color -> List.of("#ff00ffff", "#00ff00ff");
            case FlagProperty flag -> List.of(!flag.defaultValue());
            case ChoiceProperty choice -> choice.options();
            case TextProperty text -> List.of("m", "XY");
        };
    }

    private static BufferedImage draw(WidgetStyle style, Object value, Map<String, Object> properties) {
        return WidgetRenderer.render(style, input(value, properties), 960, 540);
    }

    private static int[] pixels(BufferedImage image) {
        return ((DataBufferInt) image.getRaster().getDataBuffer()).getData();
    }
}
