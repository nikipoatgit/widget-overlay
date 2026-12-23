package com.nikipo.widgetoverlay.overlay.style;

import com.nikipo.widgetoverlay.overlay.widget.MapPosition;
import com.nikipo.widgetoverlay.overlay.widget.Section;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;
import com.nikipo.widgetoverlay.overlay.widget.StyleProperty;
import com.nikipo.widgetoverlay.overlay.widget.StyleProperty.TextProperty;

import java.util.List;

/** The route has no text of its own; styles with a caption can use the label. */
public final class MapReading implements Reading {

    private static final TextProperty LABEL = new TextProperty("label", "Label", "FLIGHT PATH", Section.CONTENT);

    @Override
    public TextProperty label() {
        return LABEL;
    }

    @Override
    public String text(StyleInput input) {
        return input.value() instanceof MapPosition ? "" : MISSING;
    }

    @Override
    public List<StyleProperty<?>> properties() {
        return List.of(LABEL);
    }
}
