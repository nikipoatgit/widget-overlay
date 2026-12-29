package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.WidgetRegistry;
import com.nikipo.widgetoverlay.overlay.model.UnitSystem;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;
import com.nikipo.widgetoverlay.overlay.widget.Surfaces;
import com.nikipo.widgetoverlay.overlay.widget.WidgetRenderer;
import com.nikipo.widgetoverlay.overlay.widget.WidgetStyle;
import com.nikipo.widgetoverlay.telemetry.TelemetryCapability;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.awt.image.BufferedImage;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The surfaces move like those of an aircraft seen from behind. */
class SurfacesStyleTest {

    /** Only the surfaces are painted in this colour. */
    private static final String MARKED = "#ff00ffff";

    @ParameterizedTest
    @ValueSource(strings = {"glassSurfaces", "minimalSurfaces", "hudSurfaces"})
    void rollToTheRightRaisesTheRightAileron(String style) {
        double[] neutral = middles(style, new Surfaces(0, Double.NaN, Double.NaN, Double.NaN));
        double[] right = middles(style, new Surfaces(0.8, Double.NaN, Double.NaN, Double.NaN));
        assertTrue(right[1] < neutral[1] - 10, "right aileron up");
        assertTrue(right[0] > neutral[0] + 10, "left aileron down");
        double[] left = middles(style, new Surfaces(-0.8, Double.NaN, Double.NaN, Double.NaN));
        assertTrue(left[1] > neutral[1] + 10, "right aileron down");
        assertTrue(left[0] < neutral[0] - 10, "left aileron up");
    }

    @ParameterizedTest
    @ValueSource(strings = {"glassSurfaces", "minimalSurfaces", "hudSurfaces"})
    void noseUpRaisesTheElevator(String style) {
        double[] neutral = middles(style, new Surfaces(Double.NaN, 0, Double.NaN, Double.NaN));
        double[] up = middles(style, new Surfaces(Double.NaN, 0.8, Double.NaN, Double.NaN));
        assertTrue(up[0] < neutral[0] - 5 && up[1] < neutral[1] - 5);
    }

    @ParameterizedTest
    @ValueSource(strings = {"glassSurfaces", "minimalSurfaces", "hudSurfaces"})
    void flapsGoDown(String style) {
        double[] neutral = middles(style, new Surfaces(Double.NaN, Double.NaN, Double.NaN, 0));
        double[] down = middles(style, new Surfaces(Double.NaN, Double.NaN, Double.NaN, 1));
        assertTrue(down[0] > neutral[0] + 10 && down[1] > neutral[1] + 10);
    }

    @ParameterizedTest
    @ValueSource(strings = {"glassSurfaces", "minimalSurfaces", "hudSurfaces"})
    void yawToTheRightMovesTheRudderToTheRight(String style) {
        assertTrue(across(style, 0.8) > across(style, 0) + 5);
        assertTrue(across(style, -0.8) < across(style, 0) - 5);
    }

    @ParameterizedTest
    @ValueSource(strings = {"glassSurfaces", "minimalSurfaces", "hudSurfaces"})
    void nothingMovesWithoutAValue(String style) {
        Surfaces unknown = new Surfaces(Double.NaN, Double.NaN, Double.NaN, Double.NaN);
        for (Surfaces surfaces : new Surfaces[]{unknown, null}) {
            assertArrayEquals(new double[]{Double.NaN, Double.NaN}, middles(style, surfaces));
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"glassSurfaces", "minimalSurfaces", "hudSurfaces"})
    void surfacesStopAtTheirEnd(String style) {
        double[] full = middles(style, new Surfaces(1, 1, Double.NaN, Double.NaN));
        double[] beyond = middles(style, new Surfaces(3, 3, Double.NaN, Double.NaN));
        assertEquals(full[0], beyond[0], 0.01);
        assertEquals(full[1], beyond[1], 0.01);
    }

    private static BufferedImage draw(String id, Surfaces surfaces) {
        WidgetStyle style = new WidgetRegistry().get(TelemetryCapability.CONTROL_SURFACES).style(id);
        return WidgetRenderer.render(style, new StyleInput(surfaces, Map.of("accent", MARKED, "shadow", 0.0),
                UnitSystem.METRIC), 1920, 1080);
    }

    /** How far down the middle of the painted surfaces is, in the left and in the right half. */
    private static double[] middles(String style, Surfaces surfaces) {
        BufferedImage image = draw(style, surfaces);
        int half = image.getWidth() / 2;
        return new double[]{middle(image, 0, half)[1], middle(image, half, image.getWidth())[1]};
    }

    private static double across(String style, double rudder) {
        BufferedImage image = draw(style, new Surfaces(Double.NaN, Double.NaN, rudder, Double.NaN));
        return middle(image, 0, image.getWidth())[0];
    }

    private static double[] middle(BufferedImage image, int from, int to) {
        double sumX = 0;
        double sumY = 0;
        int count = 0;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = from; x < to; x++) {
                int pixel = image.getRGB(x, y);
                int red = pixel >> 16 & 0xFF;
                int green = pixel >> 8 & 0xFF;
                int blue = pixel & 0xFF;
                if (pixel >>> 24 > 60 && red > green + 60 && blue > green + 60) {
                    sumX += x;
                    sumY += y;
                    count++;
                }
            }
        }
        return new double[]{sumX / count, sumY / count};
    }
}
