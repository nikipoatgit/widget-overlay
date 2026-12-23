package com.nikipo.ardupilotoverlay.overlay.style;

/**
 * What a {@link TextStyle} looks like until the user changes it.
 *
 * @param mark      "None", "Line" or "Icon": what stands beside the text
 * @param font      one of {@link Lettering#NAMES}
 * @param valueSize height of the font of the value
 * @param labelSize height of the font of the label
 */
public record TextLook(String mark, String font, double valueSize, double labelSize,
                       String textColor, String labelColor, String accent, PanelLook panel) {

    public static final TextLook PLAIN = new TextLook("None", "Modern", 54, 20, "#ffffffff", "#ffffffb8", "#38bdf8ff",
            PanelLook.none());

    public TextLook withMark(String value) {
        return new TextLook(value, font, valueSize, labelSize, textColor, labelColor, accent, panel);
    }

    public TextLook withFont(String value) {
        return new TextLook(mark, value, valueSize, labelSize, textColor, labelColor, accent, panel);
    }

    public TextLook withSizes(double newValueSize, double newLabelSize) {
        return new TextLook(mark, font, newValueSize, newLabelSize, textColor, labelColor, accent, panel);
    }

    public TextLook withColors(String newText, String newLabel, String newAccent) {
        return new TextLook(mark, font, valueSize, labelSize, newText, newLabel, newAccent, panel);
    }

    public TextLook withPanel(PanelLook value) {
        return new TextLook(mark, font, valueSize, labelSize, textColor, labelColor, accent, value);
    }
}
