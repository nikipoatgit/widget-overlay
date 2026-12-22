package com.nikipo.ardupilotoverlay.overlay.style;

import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ChoiceProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Graphics2D;
import java.awt.geom.Line2D;
import java.util.ArrayList;
import java.util.List;

/** A label and a value, optionally with a line or icon beside them. {@link TextLook} makes it suit a category. */
class TextStyle extends BaseStyle {

    private static final ChoiceProperty LABEL_POSITION =
            new ChoiceProperty("labelPosition", "Label position", "Above", List.of("Above", "Below"), Section.TEXT);

    private static final double ROW_GAP = 12;
    private static final double UNIT_GAP = 7;
    private static final double MARK_GAP = 14;
    private static final double LINE_WIDTH = 4;

    private final Reading reading;
    private final Icon icon;
    private final ChoiceProperty font;
    private final NumberProperty valueSize;
    private final NumberProperty labelSize;
    private final ChoiceProperty align;
    private final ChoiceProperty mark;
    private final ColorProperty textColor;
    private final ColorProperty labelColor;
    private final ColorProperty accent;

    TextStyle(StyleCategory category, String id, String name, Subject subject, TextLook look) {
        super(category, id, name, look.panel());
        this.reading = subject.reading();
        this.icon = subject.icon();
        this.font = new ChoiceProperty(key(id, "font"), "Font", look.font(), Lettering.NAMES, Section.TEXT);
        this.valueSize = new NumberProperty(key(id, "valueSize"), "Value size", look.valueSize(), 16, 200, 2,
                Section.TEXT);
        this.labelSize = new NumberProperty(key(id, "labelSize"), "Label size", look.labelSize(), 10, 100, 2,
                Section.TEXT);
        this.align = new ChoiceProperty("align", "Align", subject.right() ? "Right" : "Left",
                List.of("Left", "Right"), Section.TEXT);
        this.mark = new ChoiceProperty(key(id, "mark"), "Mark", look.mark(), List.of("None", "Line", "Icon"),
                Section.DETAILS);
        this.textColor = Drawing.text(look.textColor());
        this.labelColor = Drawing.labelColor(look.labelColor());
        this.accent = Drawing.accent(look.accent());
    }

    @Override
    List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(reading.properties());
        all.addAll(List.of(SHOW_LABEL, textColor, labelColor, accent, font, valueSize, labelSize, align,
                LABEL_POSITION, mark));
        return all;
    }

    @Override
    boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        if (property == accent) {
            return !input.get(mark).equals("None");
        }
        if (property == align) {
            return input.get(SHOW_LABEL) || input.get(mark).equals("Line");
        }
        return property != reading.label() && property != labelColor && property != labelSize
                && property != LABEL_POSITION || input.get(SHOW_LABEL);
    }

    @Override
    Size contentSize(StyleInput input) {
        return new Layout(input).contentSize;
    }

    @Override
    void paintContent(Graphics2D g, StyleInput input) {
        Layout layout = new Layout(input);
        double width = layout.contentSize.width();
        double height = layout.contentSize.height();

        if (input.get(mark).equals("Line")) {
            // On the outer side, so it frames the text.
            double x = layout.right ? width - LINE_WIDTH / 2 : LINE_WIDTH / 2;
            Drawing.line(g, new Line2D.Double(x, 2, x, height - 2),
                    input.color(accent), LINE_WIDTH);
        } else if (input.get(mark).equals("Icon")) {
            icon.draw(g, 0, (height - layout.iconSize) / 2, layout.iconSize, input.color(accent));
        }

        double labelX = layout.right ? layout.textRight - layout.labelWidth : layout.textLeft;
        double valueX = layout.right ? layout.textRight - layout.valueRowWidth : layout.textLeft;
        layout.labelFont.draw(g, layout.label, labelX, layout.labelBaseline, input.color(labelColor));
        layout.valueFont.draw(g, layout.value, valueX, layout.valueBaseline, input.color(textColor));
        layout.unitFont.draw(g, layout.unit, valueX + layout.unitShift, layout.valueBaseline,
                input.color(textColor));
    }

    /** Measures the parts and places them. */
    private final class Layout {
        final Lettering labelFont;
        final double iconSize;
        final Lettering valueFont;
        final Lettering unitFont;
        final String label;
        final String value;
        final String unit;
        final boolean right;
        final double labelWidth;
        final double unitShift;
        final double valueRowWidth;
        final double textLeft;
        final double textRight;
        final double labelBaseline;
        final double valueBaseline;
        final Size contentSize;

        Layout(StyleInput input) {
            label = input.get(SHOW_LABEL) ? input.get(reading.label()) : "";
            value = reading.text(input);
            unit = reading.unit(input);
            // The degree sign belongs directly to its number, at the same size.
            boolean degrees = unit.startsWith("°");
            double size = input.get(valueSize);
            valueFont = Lettering.of(input.get(font), size);
            labelFont = Lettering.label(input.get(labelSize));
            iconSize = size * 0.93;
            unitFont = Lettering.of(input.get(font), degrees ? size : size * 0.52);
            right = input.get(align).equals("Right");

            labelWidth = labelFont.width(label);
            unitShift = valueFont.width(value) + (degrees ? 0 : UNIT_GAP);
            valueRowWidth = unit.isEmpty() ? valueFont.width(value) : unitShift + unitFont.width(unit);
            double textWidth = Math.max(labelWidth, valueRowWidth);
            double markWidth = switch (input.get(mark)) {
                case "Line" -> LINE_WIDTH + MARK_GAP;
                case "Icon" -> iconSize + MARK_GAP;
                default -> 0;
            };
            boolean markOnRight = right && input.get(mark).equals("Line");
            textLeft = markOnRight ? 0 : markWidth;
            textRight = textLeft + textWidth;

            double labelHeight = label.isEmpty() ? 0 : labelFont.capitalHeight();
            double gap = label.isEmpty() ? 0 : ROW_GAP;
            double textHeight = labelHeight + gap + valueFont.capitalHeight();
            double height = Math.max(textHeight, input.get(mark).equals("Icon") ? iconSize : 0);
            double top = (height - textHeight) / 2;
            if (input.get(LABEL_POSITION).equals("Above")) {
                labelBaseline = top + labelHeight;
                valueBaseline = top + textHeight;
            } else {
                valueBaseline = top + valueFont.capitalHeight();
                labelBaseline = top + textHeight;
            }
            contentSize = new Size(textRight + (markOnRight ? markWidth : 0), height);
        }
    }
}
