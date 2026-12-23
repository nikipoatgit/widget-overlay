package com.nikipo.ardupilotoverlay.overlay.style.hud;

import com.nikipo.ardupilotoverlay.overlay.style.BaseStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.Reading;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ChoiceProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

/** The settings for the value and label of a HUD style, and how both are drawn. */
final class HudText {

    private static final double CAPTION_GAP = 12;

    private final Reading reading;
    private final FlagProperty showLabel;
    private final ColorProperty color;
    private final ChoiceProperty font;
    private final NumberProperty valueSize;
    private final NumberProperty labelSize;
    private final ColorProperty labelColor;
    private final int digits;

    HudText(String id, Subject subject, String color, double valueSize, boolean showLabel) {
        this.reading = subject.reading();
        this.digits = usualDigits(subject);
        this.showLabel = new FlagProperty("showLabel", "Show label", showLabel, Section.CONTENT);
        this.color = HudLook.color(color);
        this.labelColor = color.equals(HudLook.WHITE) ? Drawing.labelColor("#ffffffe0") : HudLook.LABEL;
        this.font = new ChoiceProperty(BaseStyle.key(id, "font"), "Font", HudLook.FONT, Lettering.NAMES, Section.TEXT);
        this.valueSize = new NumberProperty(BaseStyle.key(id, "valueSize"), "Value size", valueSize, 16, 160, 2,
                Section.TEXT);
        this.labelSize = new NumberProperty(BaseStyle.key(id, "labelSize"), "Label size", 20.0, 12, 60, 1,
                Section.TEXT);
    }

    List<StyleProperty<?>> properties() {
        List<StyleProperty<?>> all = new ArrayList<>(reading.properties());
        all.addAll(List.of(showLabel, color, labelColor, font, valueSize, labelSize));
        return all;
    }

    /** Whether a setting changes anything. The label colour is also used for units. */
    boolean applies(StyleProperty<?> property, StyleInput input) {
        return input.get(showLabel) || property != reading.label() && property != labelSize
                && (property != labelColor || hasSmallUnit(input));
    }

    Color color(StyleInput input) {
        return input.color(color);
    }

    Color labelColor(StyleInput input) {
        return input.color(labelColor);
    }

    String font(StyleInput input) {
        return input.get(font);
    }

    HudValue value(StyleInput input) {
        return value(input, input.get(valueSize));
    }

    /** The value, smaller if the number and its unit would be wider than the room there is. */
    HudValue fitting(StyleInput input, double room) {
        double width = value(input).width();
        return width <= room ? value(input) : value(input, input.get(valueSize) * room / width * 0.98);
    }

    /** The value, smaller if the number alone would be wider than the room there is. */
    HudValue fittingNumber(StyleInput input, double room) {
        double width = value(input).numberRoom();
        return width <= room ? value(input) : value(input, input.get(valueSize) * room / width);
    }

    private HudValue value(StyleInput input, double size) {
        return HudValue.of(reading, input, input.get(font), size, digits);
    }

    /** Height of the label and the space to its neighbour, or 0 without a label. */
    double captionHeight(StyleInput input) {
        return caption(input).isEmpty() ? 0 : captionFont(input).capitalHeight() + CAPTION_GAP;
    }

    double captionWidth(StyleInput input) {
        return captionFont(input).width(caption(input));
    }

    /**
     * Draws the label with its upper edge at a height, smaller if there is not enough room.
     *
     * @param align 0 left, 0.5 in the middle, 1 right
     */
    void paintCaption(Graphics2D g, StyleInput input, double x, double top, double room, double align) {
        double width = captionWidth(input);
        Lettering lettering = width <= room ? captionFont(input)
                : captionFont(input, input.get(labelSize) * room / width);
        String text = caption(input);
        lettering.draw(g, text, x + align * (room - lettering.width(text)), top + lettering.capitalHeight(),
                labelColor(input));
    }

    private boolean hasSmallUnit(StyleInput input) {
        String unit = reading.unit(input);
        return !unit.isEmpty() && !unit.startsWith("°");
    }

    /** Digits before the decimal point, and one more for a minus sign. */
    private static int usualDigits(Subject subject) {
        if (!subject.kind().hasScale()) {
            return 3;
        }
        double largest = Math.max(Math.abs(subject.min()), Math.abs(subject.max()));
        return String.valueOf((int) largest).length() + (subject.min() < 0 ? 1 : 0);
    }

    private String caption(StyleInput input) {
        return input.get(showLabel) ? input.get(reading.label()) : "";
    }

    private Lettering captionFont(StyleInput input) {
        return captionFont(input, input.get(labelSize));
    }

    private Lettering captionFont(StyleInput input, double size) {
        return Lettering.of(input.get(font), size).spaced(0.05);
    }
}
