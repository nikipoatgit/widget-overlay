package com.nikipo.ardupilotoverlay.overlay.style.minimal;

import com.nikipo.ardupilotoverlay.overlay.style.BaseStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.PositionReading;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ChoiceProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

/** Latitude above longitude, with the digits below each other, under a short coloured line. */
final class PositionStyle extends BaseStyle {

    private static final String ID = "stacked";
    private static final ChoiceProperty FONT = new ChoiceProperty(key(ID, "font"), "Font", MinimalDrawing.FONT,
            Lettering.NAMES, Section.TEXT);
    private static final NumberProperty TEXT_SIZE = new NumberProperty(key(ID, "textSize"), "Text size", 38.0,
            16, 150, 2, Section.TEXT);
    private static final NumberProperty ROW_GAP = new NumberProperty(key(ID, "rowGap"), "Space between lines", 18.0,
            4, 100, 2, Section.TEXT);

    private final PositionReading reading;
    private final MinimalRule rule = new MinimalRule(ID);

    PositionStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Two lines", PanelLook.none());
        this.reading = subject.position();
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(reading.properties());
        all.remove(reading.label());
        all.addAll(List.of(MinimalDrawing.TEXT, FONT, TEXT_SIZE, ROW_GAP));
        all.addAll(rule.properties());
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return rule.applies(property, input);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        Lettering font = font(input);
        double text = Math.max(font.width(reading.latitude(input)), font.width(reading.longitude(input)));
        return new Size(Math.max(text, rule.width(input)),
                rule.height(input) + 2 * font.capitalHeight() + input.get(ROW_GAP));
    }

    private static Lettering font(StyleInput input) {
        return Lettering.of(input.get(FONT), input.get(TEXT_SIZE));
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        Lettering font = font(input);
        Size size = contentSize(input);
        rule.draw(g, input, size.width(), 0);
        paintRow(g, input, font, reading.latitude(input), size,
                size.height() - font.capitalHeight() - input.get(ROW_GAP));
        paintRow(g, input, font, reading.longitude(input), size, size.height());
    }

    /** Lined up on the right, so that digits of the same value stand below each other. */
    private static void paintRow(Graphics2D g, StyleInput input, Lettering font, String text, Size size,
                                 double baseline) {
        font.draw(g, text, size.width() - font.width(text), baseline, input.color(MinimalDrawing.TEXT));
    }
}
