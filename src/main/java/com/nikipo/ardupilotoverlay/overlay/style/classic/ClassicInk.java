package com.nikipo.ardupilotoverlay.overlay.style.classic;

import com.nikipo.ardupilotoverlay.overlay.style.BaseStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;

/** The colours of a dial: warm white on matte black with an orange needle, or the dark print of a light dial. */
record ClassicInk(ColorProperty text, ColorProperty label, ColorProperty scale, ColorProperty needle,
                  ColorProperty window) {

    /** The matte face behind all dark dials. */
    static final String FACE = "#15171bdb";
    static final String WHITE = "#f5f2ebff";
    static final String ORANGE = "#ff8a4cff";
    static final String GREEN = "#6cc596ff";
    static final String AMBER = "#f3c053ff";
    static final String CORAL = "#f47c66ff";

    static final ClassicInk DARK = new ClassicInk(Drawing.text(WHITE), Drawing.labelColor("#f5f2ebcc"),
            new ColorProperty("classic.scale", "Scale", WHITE, Section.COLORS),
            new ColorProperty(Drawing.ACCENT.key(), "Needle", ORANGE, Section.COLORS),
            new ColorProperty("classic.window", "Number window", "#00000080", Section.COLORS));

    /** With keys of its own, because the colours of a dark dial cannot be read on a light one. */
    static ClassicInk light(String id) {
        return new ClassicInk(
                new ColorProperty(BaseStyle.key(id, "text"), "Text", "#1b1e23ff", Section.COLORS),
                new ColorProperty(BaseStyle.key(id, "label"), "Label text", "#3f444dff", Section.COLORS),
                new ColorProperty(BaseStyle.key(id, "scale"), "Scale", "#1b1e23ff", Section.COLORS),
                new ColorProperty(BaseStyle.key(id, "needle"), "Needle", "#e2561fff", Section.COLORS),
                new ColorProperty(BaseStyle.key(id, "window"), "Number window", "#1b1e231c", Section.COLORS));
    }
}
