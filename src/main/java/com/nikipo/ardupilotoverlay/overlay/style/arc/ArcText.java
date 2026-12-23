package com.nikipo.ardupilotoverlay.overlay.style.arc;

import com.nikipo.ardupilotoverlay.overlay.style.BaseStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.Reading;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ChoiceProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

/** The value, unit and label of an arc style, with the settings for them. */
final class ArcText {

    /** Where a text is attached, as the fraction of its width that lies left of that point. */
    static final double LEFT = 0;
    static final double MIDDLE = 0.5;
    static final double RIGHT = 1;

    static final FlagProperty SHOW_LABEL = BaseStyle.SHOW_LABEL;
    private static final double UNIT_PART = 0.42;
    private static final double UNIT_GAP = 8;

    private final Reading reading;
    private final ChoiceProperty font;
    private final NumberProperty valueSize;
    private final NumberProperty labelSize;

    ArcText(String styleId, Reading reading, double valueSize) {
        this.reading = reading;
        this.font = new ChoiceProperty(BaseStyle.key(styleId, "font"), "Font", ArcDrawing.FONT, Lettering.NAMES,
                Section.TEXT);
        this.valueSize = new NumberProperty(BaseStyle.key(styleId, "valueSize"), "Value size", valueSize, 16, 120, 2,
                Section.TEXT);
        this.labelSize = new NumberProperty(BaseStyle.key(styleId, "labelSize"), "Label size", 18.0, 10, 60, 1,
                Section.TEXT);
    }

    List<StyleProperty<?>> properties() {
        List<StyleProperty<?>> all = new ArrayList<>(reading.properties());
        all.addAll(List.of(SHOW_LABEL, ArcDrawing.TEXT, ArcDrawing.LABEL, font, valueSize, labelSize));
        return all;
    }

    /** Whether the setting has an effect. The colour of labels may also be used for a scale. */
    boolean applies(StyleProperty<?> property, StyleInput input, boolean labelColorUsed) {
        return input.get(SHOW_LABEL) || property != reading.label() && property != labelSize
                && (property != ArcDrawing.LABEL || labelColorUsed);
    }

    String label(StyleInput input) {
        return input.get(SHOW_LABEL) ? input.get(reading.label()) : "";
    }

    double labelWidth(StyleInput input) {
        return labelFont(input, input.get(labelSize)).width(label(input));
    }

    double labelHeight(StyleInput input) {
        return label(input).isEmpty() ? 0 : labelFont(input, input.get(labelSize)).capitalHeight();
    }

    double valueHeight(StyleInput input) {
        return Lettering.of(input.get(font), input.get(valueSize)).capitalHeight();
    }

    /** Width of a number at the size of the value. */
    double width(StyleInput input, String number) {
        return Lettering.of(input.get(font), input.get(valueSize)).width(number);
    }

    /** Width of the value with its unit behind it. */
    double lineWidth(StyleInput input) {
        String unit = reading.unit(input);
        return width(input, number(input)) + (separate(unit)
                ? UNIT_GAP + Lettering.of(input.get(font), input.get(valueSize) * UNIT_PART).width(unit) : 0);
    }

    /** Draws the label, smaller if it would be too wide. */
    void paintLabel(Graphics2D g, StyleInput input, double x, double middle, double anchor, double maxWidth) {
        String label = label(input);
        double size = input.get(labelSize) * Math.min(1, maxWidth / Math.max(1, labelWidth(input)));
        draw(g, labelFont(input, size), label, x, middle, anchor, input.color(ArcDrawing.LABEL));
    }

    /** Draws the value without its unit, except for a degree sign, smaller if it would be too wide. */
    void paintValue(Graphics2D g, StyleInput input, double x, double middle, double anchor, double maxWidth) {
        String number = number(input);
        double size = input.get(valueSize) * Math.min(1, maxWidth / width(input, number));
        Lettering lettering = Lettering.of(input.get(font), size);
        // The sign hangs over, so that the digits themselves are centred.
        double overhang = anchor == MIDDLE && number.endsWith("°") ? lettering.width("°") / 2 : 0;
        draw(g, lettering, number, x + overhang, middle, anchor, input.color(ArcDrawing.TEXT));
    }

    /** Draws the unit alone, for layouts where it stands below the value. */
    void paintUnit(Graphics2D g, StyleInput input, double x, double middle, double anchor) {
        String unit = reading.unit(input);
        if (separate(unit)) {
            draw(g, Lettering.of(input.get(font), input.get(valueSize) * UNIT_PART), unit, x, middle, anchor,
                    input.color(ArcDrawing.TEXT));
        }
    }

    boolean hasUnitBelow(StyleInput input) {
        return separate(reading.unit(input));
    }

    /** Draws the value with its unit behind it on the same baseline. */
    void paintLine(Graphics2D g, StyleInput input, double left, double middle) {
        String number = number(input);
        Graphics2D part = Drawing.unflipped(g, left, lineWidth(input));
        paintValue(part, input, left, middle, LEFT, Double.MAX_VALUE);
        Lettering small = Lettering.of(input.get(font), input.get(valueSize) * UNIT_PART);
        double baseline = middle + valueHeight(input) / 2;
        paintUnit(part, input, left + width(input, number) + UNIT_GAP, baseline - small.capitalHeight() / 2, LEFT);
        part.dispose();
    }

    static void draw(Graphics2D g, Lettering lettering, String text, double x, double middle, double anchor,
                     Color color) {
        lettering.draw(g, text, x - anchor * lettering.width(text), middle + lettering.capitalHeight() / 2, color);
    }

    private Lettering labelFont(StyleInput input, double size) {
        return Lettering.of(input.get(font), size).spaced(0.05);
    }

    private String number(StyleInput input) {
        String unit = reading.unit(input);
        return reading.text(input) + (separate(unit) ? "" : unit);
    }

    /** A degree sign belongs directly to its number. */
    private static boolean separate(String unit) {
        return !unit.isEmpty() && !unit.startsWith("°");
    }
}
