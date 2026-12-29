package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.widget.StyleInput;
import com.nikipo.widgetoverlay.overlay.widget.WidgetStyle.Size;

import java.awt.Graphics2D;
import java.util.function.ToDoubleFunction;

/** Moves another part along a line to the value, such as a marker on a bar. It is hidden without a value. With "atStart" it is always where the scale starts to fill. */
final class AtValuePart implements Part {

    private final ValueRange range;
    private final ToDoubleFunction<StyleInput> length;
    private final boolean upright;
    private final boolean inside;
    private final boolean atStart;
    private final boolean stays;
    private final boolean withEnds;
    private final double withoutValue;
    private final Part content;

    AtValuePart(Fields fields) {
        range = ValueRange.read(fields);
        // Left out, it is the room that the box around it offers.
        length = fields.numberOr("length", Double.NaN);
        // From the bottom to the top instead of from left to right.
        upright = fields.has("upright") && fields.flag("upright");
        // Whether the part stops at the ends of the line instead of sticking out by half.
        inside = fields.has("inside") && fields.flag("inside");
        // A fixed mark, with "fromZero" at zero, such as a line between climbing and sinking.
        atStart = fields.has("atStart") && fields.flag("atStart");
        // Whether the size includes what sticks out at both ends.
        withEnds = fields.has("withEnds") && fields.flag("withEnds");
        // Where the part is while there is no value, from 0 to 1, instead of being hidden.
        withoutValue = fields.has("withoutValue") ? fields.opacity("withoutValue") : Double.NaN;
        // Whether the part waits at the start while there is no value instead of being hidden.
        stays = fields.has("stays") && fields.flag("stays");
        content = fields.object("content", Parts::read);
    }

    private double length(StyleInput input, Size room) {
        double wanted = length.applyAsDouble(input);
        double offered = upright ? room.height() : room.width();
        return !Double.isNaN(wanted) ? wanted : Double.isFinite(offered) ? offered : 0;
    }

    @Override
    public Size size(StyleInput input) {
        return size(input, UNLIMITED);
    }

    @Override
    public Size size(StyleInput input, Size room) {
        Size size = content.size(input);
        double along = length(input, room) + (withEnds ? along(size) : 0);
        return upright ? new Size(size.width(), along) : new Size(along, size.height());
    }

    private double along(Size size) {
        return upright ? size.height() : size.width();
    }

    @Override
    public void paint(Graphics2D g, StyleInput input) {
        paint(g, input, UNLIMITED);
    }

    @Override
    public void paint(Graphics2D g, StyleInput input, Size room) {
        boolean known = range.known(input);
        if (!known && !atStart && !stays && Double.isNaN(withoutValue)) {
            return;
        }
        double along = length(input, room);
        Size size = content.size(input);
        double own = along(size);
        double fraction = atStart ? range.start(input)
                : known || Double.isNaN(withoutValue) ? range.end(input) : withoutValue;
        double start = along * (upright ? 1 - fraction : fraction) - own / 2;
        if (withEnds) {
            start += own / 2;
        }
        if (inside) {
            start = Math.max(0, Math.min(along - own, start));
        }
        g.translate(upright ? 0 : start, upright ? start : 0);
        content.paint(g, input);
    }
}
