package com.nikipo.ardupilotoverlay.overlay.widget;

import com.nikipo.ardupilotoverlay.overlay.model.UnitSystem;
import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class WidgetRendererTest {

    /** Room for the shadow around a widget at 100 % on a 1080 pixel high video. */
    private static final int MARGIN = 14;

    /** A see-through square of 100 units. */
    private static final WidgetStyle SQUARE = new WidgetStyle() {
        @Override
        public String id() { return "square"; }
        @Override
        public String name() { return "Square"; }
        @Override
        public StyleCategory category() { return StyleCategory.MINIMAL; }
        @Override
        public List<StyleProperty<?>> properties() { return List.of(SIZE, OPACITY, SHADOW); }
        @Override
        public boolean applies(StyleProperty<?> property, StyleInput input) { return true; }
        @Override
        public Size size(StyleInput input) { return new Size(100, 100); }

        @Override
        public void paint(Graphics2D g, StyleInput input) {
            g.setColor(new Color(255, 255, 255, 150));
            g.fillRect(0, 0, 100, 100);
        }
    };

    private static StyleInput input(Map<String, Object> properties) {
        return new StyleInput(null, properties, UnitSystem.METRIC);
    }

    private static BufferedImage render(Map<String, Object> properties) {
        return WidgetRenderer.render(SQUARE, input(properties), 1920, 1080);
    }

    private static int alpha(BufferedImage image, int x, int y) {
        return image.getRGB(x, y) >>> 24;
    }

    @Test
    void sizeFollowsTheVideoAndTheSizeProperty() {
        assertEquals(128, WidgetRenderer.size(SQUARE, input(Map.of()), 1920, 1080).width());
        assertEquals(256, WidgetRenderer.size(SQUARE, input(Map.of()), 3840, 2160).width());
        assertEquals(256, WidgetRenderer.size(SQUARE, input(Map.of("size", 200)), 1080, 1920).width());
    }

    @Test
    void shadowStaysOutsideThePicture() {
        BufferedImage plain = render(Map.of("shadow", 0));
        BufferedImage shadow = render(Map.of("shadow", 100));
        assertEquals(plain.getRGB(MARGIN + 2, 64), shadow.getRGB(MARGIN + 2, 64));
        assertEquals(0, alpha(plain, MARGIN - 3, 64));
        assertTrue(alpha(shadow, MARGIN - 3, 64) > 30);
    }

    @Test
    void shadowHasItsOwnColorAndDistance() {
        Color color =
                new Color(render(Map.of("shadow", 100, "shadow.color", "#ff0000ff")).getRGB(MARGIN - 3, 64), true);
        assertTrue(color.getRed() > 240 && color.getGreen() < 15);
        BufferedImage far = render(Map.of("shadow", 100, "shadow.distance", 20));
        int middle = far.getWidth() / 2;
        int edge = (far.getHeight() - 100) / 2;
        assertEquals(0, alpha(far, middle, edge - 4));
        assertTrue(alpha(far, middle, edge + 100 + 15) > 60);
    }

    @Test
    void opacityFadesEverything() {
        BufferedImage faded = render(Map.of("opacity", 50));
        assertEquals(75, alpha(faded, 64, 64), 2);
        assertEquals(alpha(render(Map.of()), MARGIN - 3, 64) / 2.0, alpha(faded, MARGIN - 3, 64), 2);
    }

    @Test
    void rotationKeepsTheSizeOfTheWidgetAndMakesRoomForIt() {
        StyleInput turned = input(Map.of("rotation", 90));
        assertEquals(new WidgetStyle.Size(128, 128), WidgetRenderer.size(SQUARE, turned, 1920, 1080));
        assertEquals(100, WidgetRenderer.visibleSize(SQUARE, turned, 1920, 1080).width(), 1e-6);
        StyleInput diagonal = input(Map.of("rotation", 45));
        assertEquals(100 * Math.sqrt(2), WidgetRenderer.visibleSize(SQUARE, diagonal, 1920, 1080).width(), 1e-6);

        BufferedImage image = render(Map.of("rotation", 45));
        int middle = image.getWidth() / 2;
        assertEquals(150, alpha(image, middle, middle));
        assertEquals(150, alpha(image, middle, middle - 65), "corner at the top");
        assertEquals(0, alpha(image, middle - 45, middle - 45), "empty beside it");
    }
}
