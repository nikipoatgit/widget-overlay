package com.nikipo.ardupilotoverlay.overlay.style;

import com.nikipo.ardupilotoverlay.overlay.widget.MapPosition;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.TextProperty;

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
