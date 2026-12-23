package com.nikipo.ardupilotoverlay.overlay.editor;

import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.WidgetRenderer;
import com.nikipo.ardupilotoverlay.overlay.widget.WidgetStyle;
import javafx.scene.image.ImageView;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.Region;

import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;

/** Shows a rendered widget in the editor. */
final class WidgetView extends Region {

    /** Everything that affects the picture. */
    private record Content(WidgetStyle style, StyleInput input, double width, double height, double screenScale) {
    }

    private final ImageView picture = new ImageView();
    private WritableImage image;
    private Content content;

    WidgetView() {
        // Lets the user drag widgets by their transparent parts.
        setPickOnBounds(true);
        getChildren().add(picture);
    }

    /** Draws the widget again if anything changed. */
    void show(WidgetStyle style, StyleInput input, double surfaceWidth, double surfaceHeight) {
        double screenScale = getScene() == null || getScene().getWindow() == null
                ? 1 : getScene().getWindow().getOutputScaleX();
        Content newContent = new Content(style, input, surfaceWidth, surfaceHeight, screenScale);
        if (newContent.equals(content)) {
            return;
        }
        content = newContent;
        BufferedImage drawn = WidgetRenderer.render(style, input,
                surfaceWidth * screenScale, surfaceHeight * screenScale);
        int width = drawn.getWidth();
        int height = drawn.getHeight();
        if (image == null || image.getWidth() != width || image.getHeight() != height) {
            image = new WritableImage(width, height);
            picture.setImage(image);
            picture.setFitWidth(width / screenScale);
            picture.setFitHeight(height / screenScale);
            setPrefSize(width / screenScale, height / screenScale);
        }
        int[] pixels = ((DataBufferInt) drawn.getRaster().getDataBuffer()).getData();
        image.getPixelWriter().setPixels(0, 0, width, height, PixelFormat.getIntArgbPreInstance(), pixels, 0, width);
    }
}
