package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.style.Lettering;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;

import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;

/**
 * The fields "font" and "spacing" of a text.
 *
 * @param spacing between letters, as part of the size; NaN for the usual one of the font
 */
record Typeface(Function<StyleInput, String> font, double spacing) {

    /** A lighter font for captions in capitals, which the user cannot choose. */
    private static final String CAPTION = "Caption";
    private static final List<String> FONTS = Stream.concat(Fields.FONTS.stream(), Stream.of(CAPTION)).toList();

    static Typeface read(Fields fields) {
        return new Typeface(fields.choice("font", FONTS),
                fields.has("spacing") ? fields.constant("spacing") : Double.NaN);
    }

    Typeface withSpacing(double other) {
        return new Typeface(font, other);
    }

    Lettering of(StyleInput input, double size) {
        String name = font.apply(input);
        Lettering plain = name.equals(CAPTION) ? Lettering.label(size) : Lettering.of(name, size);
        return Double.isNaN(spacing) ? plain : plain.spaced(spacing);
    }
}
