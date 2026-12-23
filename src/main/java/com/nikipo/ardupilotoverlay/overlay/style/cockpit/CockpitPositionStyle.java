package com.nikipo.ardupilotoverlay.overlay.style.cockpit;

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

/** Latitude and longitude as two lines of a navigation page, with the directions in front. */
final class CockpitPositionStyle extends BaseStyle {

    private static final String ID = "cockpitPosition";
    private static final NumberProperty VALUE_SIZE =
            new NumberProperty(key(ID, "valueSize"), "Value size", 30.0, 16, 80, 2, Section.TEXT);
    private static final NumberProperty ROW_GAP =
            new NumberProperty(key(ID, "rowGap"), "Space between lines", 16.0, 4, 60, 2, Section.LAYOUT);
    private static final ChoiceProperty FONT = CockpitStyle.font(ID);

    private final PositionReading reading;

    CockpitPositionStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Navigation lines", PanelLook.box(CockpitStyle.GLASS, 8, 14));
        this.reading = subject.position();
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(reading.properties());
        all.addAll(List.of(SHOW_LABEL, CockpitStyle.TEXT, CockpitStyle.LABEL_COLOR, CockpitStyle.ACCENT, FONT,
                VALUE_SIZE, ROW_GAP));
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return property != reading.label() && property != CockpitStyle.LABEL_COLOR || input.get(SHOW_LABEL);
    }

    private static Lettering font(StyleInput input) {
        return Lettering.of(input.get(FONT), input.get(VALUE_SIZE));
    }

    /** Distance from the letter of the direction to the end of the number. */
    private double width(StyleInput input) {
        Lettering font = font(input);
        return 1.3 * input.get(VALUE_SIZE) + Math.max(font.width(number(reading.latitude(input))),
                font.width(number(reading.longitude(input))));
    }

    @Override
    protected Size contentSize(StyleInput input) {
        double label = input.get(SHOW_LABEL) ? Lettering.label(19).width(input.get(reading.label())) : 0;
        return new Size(Math.max(label, width(input)),
                top(input) + 2 * font(input).capitalHeight() + input.get(ROW_GAP));
    }

    private static double top(StyleInput input) {
        return input.get(SHOW_LABEL) ? 32 : 0;
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        if (input.get(SHOW_LABEL)) {
            Lettering label = Lettering.label(19);
            label.draw(g, input.get(reading.label()), 0, label.capitalHeight(), input.color(CockpitStyle.LABEL_COLOR));
        }
        double height = font(input).capitalHeight();
        paintRow(g, input, reading.latitude(input), top(input) + height);
        paintRow(g, input, reading.longitude(input), top(input) + 2 * height + input.get(ROW_GAP));
    }

    private void paintRow(Graphics2D g, StyleInput input, String text, double baseline) {
        Lettering font = font(input);
        String number = number(text);
        font.draw(g, text.substring(number.length()).strip(), 0, baseline, input.color(CockpitStyle.ACCENT));
        CockpitStyle.drawRight(g, font, number, contentSize(input).width(), baseline, input.color(CockpitStyle.TEXT));
    }

    /** The part before the direction, as in "19.5° N". */
    private static String number(String text) {
        int end = text.lastIndexOf(' ');
        return end < 0 ? text : text.substring(0, end);
    }
}
