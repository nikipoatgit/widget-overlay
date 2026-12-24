package com.nikipo.widgetoverlay.overlay.style.cockpit;

import com.nikipo.widgetoverlay.overlay.style.BaseStyle;
import com.nikipo.widgetoverlay.overlay.style.Drawing;
import com.nikipo.widgetoverlay.overlay.style.Lettering;
import com.nikipo.widgetoverlay.overlay.style.NumberReading;
import com.nikipo.widgetoverlay.overlay.style.PanelLook;
import com.nikipo.widgetoverlay.overlay.style.Reading;
import com.nikipo.widgetoverlay.overlay.style.StatusReading;
import com.nikipo.widgetoverlay.overlay.style.Subject;
import com.nikipo.widgetoverlay.overlay.widget.Section;
import com.nikipo.widgetoverlay.overlay.widget.StyleCategory;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;
import com.nikipo.widgetoverlay.overlay.widget.StyleProperty;
import com.nikipo.widgetoverlay.overlay.widget.StyleProperty.ChoiceProperty;
import com.nikipo.widgetoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.widgetoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Line2D;
import java.util.ArrayList;
import java.util.List;

/** One line of a data block, label on the left and value on the right. Several of them line up as a table. */
final class CockpitDataStyle extends BaseStyle {

    private static final String ID = "cockpitData";
    private static final NumberProperty VALUE_SIZE =
            new NumberProperty(key(ID, "valueSize"), "Value size", 30.0, 16, 80, 2, Section.TEXT);
    private static final NumberProperty LABEL_SIZE =
            new NumberProperty(key(ID, "labelSize"), "Label size", 20.0, 12, 50, 1, Section.TEXT);
    private static final FlagProperty DIVIDER =
            new FlagProperty(key(ID, "divider"), "Line between", true, Section.DETAILS);
    private static final FlagProperty SHOW_UNIT =
            new FlagProperty(key(ID, "showUnit"), "Show unit", true, Section.CONTENT);
    private static final ChoiceProperty FONT = CockpitStyle.font(ID);

    private static final double GAP = 14;

    private final Reading reading;
    private final boolean hasUnit;
    private final NumberProperty width;

    CockpitDataStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Data line", PanelLook.box(CockpitStyle.GLASS, 6, 12));
        this.reading = subject.reading();
        this.hasUnit = reading instanceof NumberReading;
        double usual = subject.kind() == Subject.Kind.NUMBER ? 300 : 270;
        this.width = new NumberProperty(key(ID, "width"), "Width", usual, 120, 1000, 10, Section.LAYOUT);
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(reading.properties());
        all.addAll(hasUnit ? List.of(SHOW_UNIT, CockpitStyle.TEXT) : CockpitStyle.STATES.properties());
        all.addAll(List.of(CockpitStyle.LABEL_COLOR, width, FONT, VALUE_SIZE, LABEL_SIZE, DIVIDER));
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        if (reading instanceof NumberReading number) {
            return property == SHOW_UNIT ? !input.get(number.unit()).isEmpty()
                    : property != number.unit() || input.get(SHOW_UNIT);
        }
        return true;
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(input.get(width), Lettering.of(input.get(FONT), input.get(VALUE_SIZE)).capitalHeight() + 4);
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        Size size = contentSize(input);
        Color small = input.color(CockpitStyle.LABEL_COLOR);
        // The label takes at most half of the line, less if the line is short, and the value fits into the rest.
        String label = input.get(reading.label());
        Lettering labelFont = CockpitStyle.labelLettering(label, input.get(LABEL_SIZE),
                Math.min(size.width() / 2, size.width() - 2 * GAP - 60));
        double middle = size.height() / 2;
        labelFont.draw(g, label, 0, middle + labelFont.capitalHeight() / 2, small);
        double left = label.isEmpty() ? 0 : labelFont.width(label) + GAP;
        if (input.get(DIVIDER) && !label.isEmpty()) {
            Drawing.line(g, new Line2D.Double(left, 0, left, size.height()), Drawing.faded(small, 0.6), 2);
            left += GAP;
        }

        String unit = hasUnit && input.get(SHOW_UNIT) ? reading.unit(input) : "";
        String text = reading.text(input);
        if (unit.startsWith("°")) {
            // Belongs directly to its number, at the same size.
            text += unit;
            unit = "";
        }
        Lettering font = Lettering.of(input.get(FONT), input.get(VALUE_SIZE));
        Lettering unitFont = labelFont.fitting(unit, 0.4 * (size.width() - left));
        double unitWidth = unit.isEmpty() ? 0 : unitFont.width(unit) + 5;
        double room = size.width() - left - unitWidth;
        if (font.width(text) > room) {
            font = Lettering.of(input.get(FONT), input.get(VALUE_SIZE) * room / font.width(text));
        }
        double baseline = middle + font.capitalHeight() / 2;
        font.drawWithUnit(g, text, size.width() - unitWidth - font.width(text), baseline, valueColor(input),
                unitFont, unit, 5, small);
    }

    private Color valueColor(StyleInput input) {
        return reading instanceof StatusReading status
                ? CockpitStyle.STATES.of(input, status.level(input)) : input.color(CockpitStyle.TEXT);
    }
}
