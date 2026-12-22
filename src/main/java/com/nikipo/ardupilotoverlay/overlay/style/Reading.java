package com.nikipo.ardupilotoverlay.overlay.style;

import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.TextProperty;

import java.util.List;

/** The value of a widget as text, with the settings that affect it. Shared by the styles of a widget. */
public interface Reading {

    String MISSING = "--";

    TextProperty label();

    /** The value without its unit, or {@link #MISSING}. */
    String text(StyleInput input);

    default String unit(StyleInput input) {
        return "";
    }

    List<StyleProperty<?>> properties();
}
