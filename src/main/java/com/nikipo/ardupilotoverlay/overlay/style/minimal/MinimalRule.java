package com.nikipo.ardupilotoverlay.overlay.style.minimal;

import com.nikipo.ardupilotoverlay.overlay.style.BaseStyle;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

/** The short coloured line that stands above large type. */
final class MinimalRule {

    private static final double GAP = 18;

    private final FlagProperty shown;
    private final NumberProperty length;
    private final NumberProperty thickness;

    MinimalRule(String styleId) {
        shown = new FlagProperty(BaseStyle.key(styleId, "line"), "Show line", true, Section.CONTENT);
        length = new NumberProperty(BaseStyle.key(styleId, "lineLength"), "Line length", 40.0, 4, 600, 4,
                Section.DETAILS);
        thickness = new NumberProperty(BaseStyle.key(styleId, "lineWidth"), "Line thickness", 5.0, 1, 30, 1,
                Section.DETAILS);
    }

    List<StyleProperty<?>> properties() {
        return List.of(shown, MinimalDrawing.ACCENT, length, thickness);
    }

    boolean applies(StyleProperty<?> property, StyleInput input) {
        return property != MinimalDrawing.ACCENT && property != length && property != thickness || input.get(shown);
    }

    double width(StyleInput input) {
        return input.get(shown) ? input.get(length) : 0;
    }

    /** Including the space below it. */
    double height(StyleInput input) {
        return input.get(shown) ? input.get(thickness) + GAP : 0;
    }

    /** @param side 0 for the left end of the room, 1 for the right end */
    void draw(Graphics2D g, StyleInput input, double room, double side) {
        if (input.get(shown)) {
            g.setColor(input.color(MinimalDrawing.ACCENT));
            g.fill(new Rectangle2D.Double((room - input.get(length)) * side, 0,
                    input.get(length), input.get(thickness)));
        }
    }
}
