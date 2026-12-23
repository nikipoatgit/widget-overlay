package com.nikipo.ardupilotoverlay.overlay.style.cards;

import com.nikipo.ardupilotoverlay.overlay.style.AttitudeReading;
import com.nikipo.ardupilotoverlay.overlay.style.BaseStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.NumberReading;
import com.nikipo.ardupilotoverlay.overlay.style.Reading;
import com.nikipo.ardupilotoverlay.overlay.widget.Attitude;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ChoiceProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Graphics2D;
import java.util.List;
import java.util.function.ToDoubleFunction;

/** The numbers for roll and pitch on the attitude cards, each with a small name above it. */
final class CardsAngles {

    private static final double GAP = 11;

    final ColorProperty text;
    private final NumberProperty decimals = NumberReading.decimals(0);
    private final FlagProperty shown;
    private final ColorProperty label;
    private final ChoiceProperty font;
    private final NumberProperty size;
    private final NumberProperty labelSize;

    CardsAngles(String id, CardsTheme theme, double valueSize) {
        shown = new FlagProperty(BaseStyle.key(id, "numbers"), "Show numbers", true, Section.CONTENT);
        text = Drawing.text(theme.text());
        label = Drawing.labelColor(theme.label());
        font = new ChoiceProperty(BaseStyle.key(id, "font"), "Font", CardsTheme.FONT, Lettering.NAMES, Section.TEXT);
        size = new NumberProperty(BaseStyle.key(id, "valueSize"), "Value size", valueSize, 16, 100, 2, Section.TEXT);
        labelSize = new NumberProperty(BaseStyle.key(id, "labelSize"), "Label size", 19.0, 10, 60, 1, Section.TEXT);
    }

    List<StyleProperty<?>> properties() {
        return List.of(shown, decimals, text, label, font, size, labelSize);
    }

    boolean applies(StyleProperty<?> property, StyleInput input) {
        return property == shown || !properties().contains(property) || input.get(shown);
    }

    double height(StyleInput input) {
        return input.get(shown)
                ? name(input).capitalHeight() + GAP + Lettering.of(input.get(font), input.get(size)).capitalHeight()
                : 0;
    }

    void paint(Graphics2D g, StyleInput input, String name, ToDoubleFunction<Attitude> angle, double x, double top,
               double room) {
        if (!input.get(shown)) {
            return;
        }
        Attitude attitude = AttitudeReading.attitude(input);
        String value = attitude == null ? Reading.MISSING
                : NumberReading.format(angle.applyAsDouble(attitude), input.get(decimals).intValue()) + "°";
        Lettering names = name(input);
        names.draw(g, name, x, top + names.capitalHeight(), input.color(label));
        Lettering.of(input.get(font), input.get(size)).fitting(value, room)
                .draw(g, value, x, top + height(input), input.color(text));
    }

    private Lettering name(StyleInput input) {
        return Lettering.of(input.get(font), input.get(labelSize)).spaced(0.03);
    }
}
