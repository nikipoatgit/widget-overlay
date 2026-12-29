package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.widget.StyleInput;
import com.nikipo.widgetoverlay.overlay.widget.WidgetStyle.Size;

import java.awt.Graphics2D;
import java.util.function.ToDoubleFunction;

/**
 * Repeats another part, such as a small cross or dot, in rows and columns with the same distance in both
 * directions. Suits the background of maps, radars and charts.
 *
 * <p>Fields: "width" and "height" of the area, "count" of the parts in a row, and the "content", which is drawn
 * around each point.
 */
final class GridPart extends SizedPart {

    /** More would be a plain area, and slow. */
    private static final int MOST = 100;

    private final ToDoubleFunction<StyleInput> count;
    private final Part content;

    GridPart(Fields fields) {
        super(fields);
        count = fields.numberFrom(0, "count");
        content = fields.object("content", Parts::read);
    }

    @Override
    void paintArea(Graphics2D g, StyleInput input, Size size) {
        int columns = (int) Math.min(MOST, count.applyAsDouble(input));
        double distance = size.width() / (columns + 1);
        // An area without width has no distance between the rows.
        int rows = distance > 0 ? (int) Math.min(10 * MOST, size.height() / distance) : 0;
        double top = (size.height() - (rows - 1) * distance) / 2;
        for (int row = 0; row < rows; row++) {
            for (int column = 1; column <= columns; column++) {
                Graphics2D own = (Graphics2D) g.create();
                own.translate(column * distance, top + row * distance);
                content.paint(own, input);
                own.dispose();
            }
        }
    }
}
