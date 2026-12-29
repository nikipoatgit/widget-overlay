package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.widget.StyleInput;

/** How rows and rings of segments grow from the smallest segment to full size. */
enum Growth {
    /** The first is the smallest and the last has full size. */
    TO_LAST,
    /** Evenly along the scale, whose end has full size. */
    TO_END,
    /** From where the filled part starts, see "fromZero", to the end that is farthest from it. */
    FROM_ZERO;

    /** From 0 for the smallest to 1 for full size. */
    double of(int index, int count, ValueRange range, StyleInput input) {
        return switch (this) {
            case TO_LAST -> count == 1 ? 1 : (double) index / (count - 1);
            case TO_END -> (double) index / count;
            case FROM_ZERO -> {
                double zero = range.start(input);
                yield Math.abs((index + 0.5) / count - zero) / Math.max(zero, 1 - zero);
            }
        };
    }
}
