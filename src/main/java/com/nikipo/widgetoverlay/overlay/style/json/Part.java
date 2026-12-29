package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.widget.StyleInput;
import com.nikipo.widgetoverlay.overlay.widget.WidgetStyle.Size;

import java.awt.Graphics2D;

/** Something that a widget file can put into a widget. */
interface Part {

    Size POINT = new Size(0, 0);
    Size UNLIMITED = new Size(Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY);

    /** Instruments and shapes that are drawn around a point have no size of their own. */
    default Size size(StyleInput input) {
        return POINT;
    }

    /** Draws inside the rectangle from 0,0 to {@link #size}, or around 0,0. */
    void paint(Graphics2D g, StyleInput input);

    /**
     * The size when a row, column or layer offers this room. Only parts that shrink or fill look at the room.
     * It is infinite in a direction in which nothing limits the part.
     */
    default Size size(StyleInput input, Size room) {
        return size(input);
    }

    /** Draws inside the rectangle from 0,0 to {@link #size(StyleInput, Size)}. */
    default void paint(Graphics2D g, StyleInput input, Size room) {
        paint(g, input);
    }
}
