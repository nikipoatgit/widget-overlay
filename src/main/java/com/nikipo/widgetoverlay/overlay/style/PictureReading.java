package com.nikipo.widgetoverlay.overlay.style;

import com.nikipo.widgetoverlay.overlay.widget.Section;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;
import com.nikipo.widgetoverlay.overlay.widget.StyleProperty;
import com.nikipo.widgetoverlay.overlay.widget.StyleProperty.TextProperty;

import java.util.List;

/**
 * A value that is drawn and has no text of its own, such as the route. Styles with a caption can use the label.
 *
 * @param value the class of the value
 */
public record PictureReading(TextProperty label, Class<?> value) implements Reading {

    public PictureReading(String label, Class<?> value) {
        this(new TextProperty("label", "Label", label, Section.CONTENT), value);
    }

    public boolean known(StyleInput input) {
        return value.isInstance(input.value());
    }

    @Override
    public String text(StyleInput input) {
        return known(input) ? "" : MISSING;
    }

    @Override
    public List<StyleProperty<?>> properties() {
        return List.of(label);
    }
}
