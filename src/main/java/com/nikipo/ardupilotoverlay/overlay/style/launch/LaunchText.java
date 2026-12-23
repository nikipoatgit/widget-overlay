package com.nikipo.ardupilotoverlay.overlay.style.launch;

import com.nikipo.ardupilotoverlay.overlay.style.BaseStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.Reading;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ChoiceProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.List;

/** The lettering of all launch styles: a white value, a grey unit and a small caption in spaced capitals. */
final class LaunchText {

    /** Near black, dense enough for small text over snow. */
    static final String PLATE = "#06080bb8";
    static final String WHITE = "#ffffffff";

    static final double LEFT = 0;
    static final double CENTER = 0.5;
    static final double RIGHT = 1;

    static final FlagProperty SHOW_LABEL = BaseStyle.SHOW_LABEL;
    private static final ColorProperty TEXT = Drawing.text(WHITE);
    private static final ColorProperty LABEL = Drawing.labelColor("#ffffffc4");

    private static final double LABEL_TRACKING = 0.09;
    private static final double LINE_HEIGHT = 1.5;

    private final ChoiceProperty font;
    private final NumberProperty valueSize;
    private final NumberProperty labelSize;

    LaunchText(String styleId, double valueSize, double labelSize) {
        this.font = new ChoiceProperty(BaseStyle.key(styleId, "font"), "Font", "Titillium", Lettering.NAMES,
                Section.TEXT);
        this.valueSize = new NumberProperty(BaseStyle.key(styleId, "valueSize"), "Value size", valueSize, 16, 120, 2,
                Section.TEXT);
        this.labelSize = new NumberProperty(BaseStyle.key(styleId, "labelSize"), "Label size", labelSize, 10, 60, 1,
                Section.TEXT);
    }

    List<StyleProperty<?>> properties() {
        return List.of(SHOW_LABEL, TEXT, LABEL, font, valueSize, labelSize);
    }

    /**
     * Whether a text setting changes anything.
     *
     * @param moreGrey whether something besides label and unit is drawn in the label colour
     */
    boolean applies(StyleProperty<?> property, StyleInput input, Reading reading, boolean moreGrey) {
        boolean ofLabel = property == reading.label() || property == labelSize
                || property == LABEL && !moreGrey && reading.unit(input).isEmpty();
        return !ofLabel || showsLabel(input);
    }

    Color textColor(StyleInput input) {
        return input.color(TEXT);
    }

    Color labelColor(StyleInput input) {
        return input.color(LABEL);
    }

    Lettering valueFont(StyleInput input) {
        return Lettering.of(input.get(font), input.get(valueSize));
    }

    Lettering labelFont(StyleInput input) {
        return Lettering.of(input.get(font), input.get(labelSize)).spaced(LABEL_TRACKING);
    }

    boolean showsLabel(StyleInput input) {
        return input.get(SHOW_LABEL);
    }

    /** The label, or nothing when it is hidden. */
    String label(StyleInput input, Reading reading) {
        return showsLabel(input) ? input.get(reading.label()) : "";
    }

    /** @param size compared with the value; the percent sign of the font is drawn small and gets more */
    Lettering unitFont(StyleInput input, String unit, double size) {
        return valueFont(input).resized(unit.equals("%") ? size * 1.4 : size);
    }

    /** Draws the label above a baseline, on two lines if it is too wide for one. */
    void paintLabel(Graphics2D g, StyleInput input, Reading reading, double x, double baseline, double anchor,
                    double maxWidth) {
        String text = label(input, reading);
        Lettering full = labelFont(input);
        int split = full.width(text) > maxWidth ? middleSpace(text) : -1;
        String first = split < 0 ? "" : text.substring(0, split);
        String last = text.substring(split + 1);
        Lettering fitted = fit(full, maxWidth, first, last);
        draw(g, fitted, first, x, baseline - fitted.capitalHeight() * LINE_HEIGHT, anchor, labelColor(input));
        draw(g, fitted, last, x, baseline, anchor, labelColor(input));
    }

    /**
     * Draws a value with its unit behind it.
     *
     * @param widest the longest usual value, so that the size stays the same when digits are added
     * @return where the text starts
     */
    double paintValue(Graphics2D g, StyleInput input, String value, String unit, String widest,
                      double x, double baseline, double anchor, double maxWidth) {
        // The degree sign belongs directly to its number, at the same size.
        boolean degrees = unit.startsWith("°");
        double gap = unit.isEmpty() || degrees ? 0 : input.get(valueSize) * 0.16;
        Lettering unitFont = degrees ? valueFont(input) : unitFont(input, unit, 0.56);
        double unitWidth = gap + unitFont.width(unit);
        Lettering number = fit(valueFont(input), maxWidth - unitWidth, value, widest);
        double left = x - anchor * (number.width(value) + unitWidth);
        number.drawWithUnit(g, value, left, baseline, textColor(input), unitFont, unit, gap,
                degrees ? textColor(input) : labelColor(input));
        return left;
    }

    /** @param anchor the part of the text left of x, such as {@link #CENTER} */
    static void draw(Graphics2D g, Lettering font, String text, double x, double baseline, double anchor,
                     Color color) {
        font.draw(g, text, x - anchor * font.width(text), baseline, color);
    }

    /** The font, made smaller if one of the texts would be too wide. */
    static Lettering fit(Lettering font, double maxWidth, String... texts) {
        double widest = 0;
        for (String text : texts) {
            widest = Math.max(widest, font.width(text));
        }
        return widest > maxWidth ? font.resized(Math.max(0.05, maxWidth / widest)) : font;
    }

    /** The space closest to the middle, or -1. */
    private static int middleSpace(String text) {
        int before = text.lastIndexOf(' ', text.length() / 2);
        int after = text.indexOf(' ', text.length() / 2);
        return before < 0 || after >= 0 && after + before < text.length() ? after : before;
    }
}
