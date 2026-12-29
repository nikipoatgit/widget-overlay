package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.WidgetRegistry;
import com.nikipo.widgetoverlay.overlay.model.UnitSystem;
import com.nikipo.widgetoverlay.overlay.widget.Attitude;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;
import com.nikipo.widgetoverlay.overlay.widget.StyleProperty;
import com.nikipo.widgetoverlay.overlay.widget.WidgetRenderer;
import com.nikipo.widgetoverlay.overlay.widget.WidgetStyle;
import com.nikipo.widgetoverlay.telemetry.TelemetryCapability;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The mark of the wanted attitude in all styles with a horizon. */
class WantedAttitudeTest {

    private static final String KEY = "wantedAttitude";
    private static final Attitude WITHOUT_WANTED = new Attitude(0, 3);

    static List<WidgetStyle> styles() {
        return new WidgetRegistry().get(TelemetryCapability.ROLL_PITCH).styles().stream()
                .filter(style -> setting(style).isPresent()).toList();
    }

    @Test
    void allStylesWithAHorizonHaveTheMark() {
        assertEquals(15, styles().size());
    }

    @ParameterizedTest
    @MethodSource("styles")
    void theSettingIsOffAndOfferedOnlyWithWantedValues(WidgetStyle style) {
        StyleProperty<?> setting = setting(style).orElseThrow();
        assertEquals(false, setting.defaultValue());
        assertTrue(style.applies(setting, input(wanted(0, 5), false)));
        assertFalse(style.applies(setting, input(WITHOUT_WANTED, false)));
        assertFalse(style.applies(setting, input(null, false)));
    }

    @ParameterizedTest
    @MethodSource("styles")
    void nothingIsDrawnWhenTheSettingIsOffOrThereIsNoWantedValue(WidgetStyle style) {
        assertNull(difference(draw(style, WITHOUT_WANTED, false), draw(style, wanted(20, 10), false)));
        assertNull(difference(draw(style, WITHOUT_WANTED, false), draw(style, WITHOUT_WANTED, true)));
        assertNull(difference(draw(style, null, false), draw(style, null, true)));
    }

    @ParameterizedTest
    @MethodSource("styles")
    void theMarkIsOnTheSymbolWhenReachedAndAboveItWhenTheNoseShouldGoUp(WidgetStyle style) {
        Rectangle reached = mark(style, wanted(0, 3));
        Rectangle above = mark(style, wanted(0, 9));
        Rectangle below = mark(style, wanted(0, -3));
        assertEquals(reached.getCenterX(), above.getCenterX(), 1.5);
        assertTrue(above.getCenterY() < reached.getCenterY() - 5);
        assertEquals(reached.getCenterY() - above.getCenterY(), below.getCenterY() - reached.getCenterY(), 2);
    }

    @ParameterizedTest
    @MethodSource("styles")
    void theRightSideOfTheMarkIsLowerWhenTheAircraftShouldRollRight(WidgetStyle style) {
        BufferedImage off = draw(style, wanted(30, 3), false);
        BufferedImage on = draw(style, wanted(30, 3), true);
        Rectangle all = difference(off, on);
        int third = all.width / 3;
        Rectangle left = difference(part(off, all.x, third), part(on, all.x, third));
        int right = all.x + all.width - third;
        assertTrue(left.getCenterY() < difference(part(off, right, third), part(on, right, third)).getCenterY() - 5);
    }

    private static Attitude wanted(double roll, double pitch) {
        return new Attitude(WITHOUT_WANTED.roll(), WITHOUT_WANTED.pitch(), roll, pitch);
    }

    private static Optional<StyleProperty<?>> setting(WidgetStyle style) {
        for (StyleProperty<?> property : style.properties()) {
            if (property.key().equals(KEY)) {
                return Optional.of(property);
            }
        }
        return Optional.empty();
    }

    private static StyleInput input(Attitude attitude, boolean on) {
        return new StyleInput(attitude, Map.of(KEY, on, "shadow", 0.0), UnitSystem.METRIC);
    }

    private static BufferedImage draw(WidgetStyle style, Attitude attitude, boolean on) {
        return WidgetRenderer.render(style, input(attitude, on), 1920, 1080);
    }

    private static BufferedImage part(BufferedImage image, int x, int width) {
        return image.getSubimage(x, 0, width, image.getHeight());
    }

    private static Rectangle mark(WidgetStyle style, Attitude attitude) {
        return difference(draw(style, attitude, false), draw(style, attitude, true));
    }

    /** Around all pixels that are not the same, or null if there are none. */
    private static Rectangle difference(BufferedImage one, BufferedImage other) {
        assertEquals(one.getWidth(), other.getWidth());
        assertEquals(one.getHeight(), other.getHeight());
        Rectangle all = null;
        for (int y = 0; y < one.getHeight(); y++) {
            for (int x = 0; x < one.getWidth(); x++) {
                if (one.getRGB(x, y) != other.getRGB(x, y)) {
                    Rectangle pixel = new Rectangle(x, y, 1, 1);
                    all = all == null ? pixel : all.union(pixel);
                }
            }
        }
        return all;
    }
}
