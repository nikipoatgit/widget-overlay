package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.widget.StyleInput;
import com.nikipo.widgetoverlay.overlay.widget.WidgetStyle.Size;

import java.awt.Graphics2D;
import java.util.function.ToDoubleFunction;

/** A part with the fields "width" and "height". One that is left out takes the room that the box around it offers. */
abstract class SizedPart implements Part {

    private final ToDoubleFunction<StyleInput> width;
    private final ToDoubleFunction<StyleInput> height;

    SizedPart(Fields fields) {
        width = fields.numberOr("width", Double.NaN);
        height = fields.numberOr("height", Double.NaN);
    }

    /** Draws inside the rectangle from 0,0 to the size. */
    abstract void paintArea(Graphics2D g, StyleInput input, Size size);

    @Override
    public Size size(StyleInput input) {
        return size(input, UNLIMITED);
    }

    @Override
    public Size size(StyleInput input, Size room) {
        return new Size(length(width.applyAsDouble(input), room.width()),
                length(height.applyAsDouble(input), room.height()));
    }

    private static double length(double wanted, double room) {
        return !Double.isNaN(wanted) ? wanted : Double.isFinite(room) ? room : 0;
    }

    @Override
    public void paint(Graphics2D g, StyleInput input) {
        paint(g, input, UNLIMITED);
    }

    @Override
    public void paint(Graphics2D g, StyleInput input, Size room) {
        paintArea(g, input, size(input, room));
    }
}
