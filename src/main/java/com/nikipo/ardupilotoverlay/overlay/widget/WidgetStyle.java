package com.nikipo.ardupilotoverlay.overlay.widget;

import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Graphics2D;
import java.util.List;

/**
 * One way to draw a widget. Styles draw in units of a 1080 pixel high video, so
 * their size is the size that suits the widget at 100 %. {@link WidgetRenderer}
 * scales them to the real size.
 */
public interface WidgetStyle {

    /** Offered by every style and handled by {@link WidgetRenderer}. */
    NumberProperty SIZE = new NumberProperty("size", "Size (%)", 100.0, 20, 500, 10, Section.LAYOUT);
    NumberProperty ROTATION = new NumberProperty("rotation", "Rotation (°)", 0.0, -180, 180, 1, Section.LAYOUT);
    /** For the other side of the video. Only offered by styles that look different when flipped. */
    FlagProperty FLIPPED = new FlagProperty("flipped", "Flip left and right", false, Section.LAYOUT);
    NumberProperty OPACITY =
            new NumberProperty("opacity", "Whole widget opacity (%)", 100.0, 0, 100, 5, Section.LAYOUT);
    /** Off unless the user wants it. */
    NumberProperty SHADOW = new NumberProperty("shadow", "Shadow strength (%)", 0.0, 0, 100, 5, Section.SHADOW);
    NumberProperty SHADOW_BLUR = new NumberProperty("shadow.blur", "Blur", 5.0, 0, 30, 1, Section.SHADOW);
    NumberProperty SHADOW_DISTANCE = new NumberProperty("shadow.distance", "Distance", 2.0, 0, 30, 1, Section.SHADOW);
    ColorProperty SHADOW_COLOR = new ColorProperty("shadow.color", "Shadow", "#000000ff", Section.SHADOW);

    record Size(double width, double height) {
    }

    /** Identifies the style in project files, so it must not change. */
    String id();

    String name();

    StyleCategory category();

    /** Everything the user can change. */
    List<StyleProperty<?>> properties();

    /** Whether a setting changes anything at the moment. The properties panel hides the others. */
    boolean applies(StyleProperty<?> property, StyleInput input);

    Size size(StyleInput input);

    /** Draws inside the rectangle from 0,0 to {@link #size} on an empty image. */
    void paint(Graphics2D g, StyleInput input);
}
