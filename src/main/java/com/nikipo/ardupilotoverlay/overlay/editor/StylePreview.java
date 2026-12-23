package com.nikipo.ardupilotoverlay.overlay.editor;

import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.WidgetRenderer;
import com.nikipo.ardupilotoverlay.overlay.widget.WidgetStyle;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;

/** A small picture of a style, as large as fits. */
final class StylePreview extends StackPane {

    private static final double PADDING = 5;

    StylePreview(WidgetStyle style, StyleInput input, double width, double height) {
        WidgetView view = new WidgetView();
        WidgetStyle.Size full = WidgetRenderer.size(style, input, 1920, 1080);
        double scale = Math.min((width - 2 * PADDING) / full.width(), (height - 2 * PADDING) / full.height());
        view.show(style, input, 1920 * scale, 1080 * scale);
        view.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        getChildren().add(view);
        setMinSize(width, height);
        setMaxSize(width, height);
        setMouseTransparent(true);
        getStyleClass().add("style-preview-background");
    }
}
