package com.nikipo.ardupilotoverlay.overlay.style.minimal;

import com.nikipo.ardupilotoverlay.overlay.style.BaseStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.NumberReading;
import com.nikipo.ardupilotoverlay.overlay.style.Reading;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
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

/** A value in large type with a small unit, and a small caption above it. */
final class MinimalText {

    private static final double CAPTION_GAP = 13;
    /** Empty space beside a digit, as part of the font size. Removed, so large type lines up with thin lines. */
    private static final double SIDE_SPACE = 0.045;

    private final Reading reading;
    private final FlagProperty showCaption;
    private final ChoiceProperty font;
    private final NumberProperty valueSize;
    private final NumberProperty captionSize;
    private final ChoiceProperty unitPlace;

    MinimalText(String styleId, Subject subject, double valueSize, boolean raisedUnit) {
        this(styleId, subject, valueSize, raisedUnit, true);
    }

    /** @param caption whether the label is shown at first */
    MinimalText(String styleId, Subject subject, double valueSize, boolean raisedUnit, boolean caption) {
        this.reading = subject.reading();
        this.showCaption = new FlagProperty("showLabel", "Show label", caption,
                Section.CONTENT);
        this.font = new ChoiceProperty(BaseStyle.key(styleId, "font"), "Font", MinimalDrawing.FONT,
                Lettering.NAMES, Section.TEXT);
        this.valueSize = new NumberProperty(BaseStyle.key(styleId, "valueSize"), "Value size", valueSize, 20, 200, 2,
                Section.TEXT);
        this.captionSize = new NumberProperty(BaseStyle.key(styleId, "labelSize"), "Label size", 18.0, 10, 80, 1,
                Section.TEXT);
        this.unitPlace = new ChoiceProperty(BaseStyle.key(styleId, "unitPlace"), "Unit position",
                raisedUnit ? "Raised" : "On the line", List.of("Raised", "On the line"), Section.TEXT);
    }

    List<StyleProperty<?>> properties() {
        List<StyleProperty<?>> all = new ArrayList<>(reading.properties());
        all.addAll(List.of(showCaption, MinimalDrawing.TEXT, MinimalDrawing.LABEL, font, valueSize, captionSize));
        // A degree sign always stays at its number.
        if (reading instanceof NumberReading number && !number.unit().defaultValue().isEmpty()
                && !isDegrees(number.unit().defaultValue())) {
            all.add(unitPlace);
        }
        return all;
    }

    boolean applies(StyleProperty<?> property, StyleInput input) {
        if (property == unitPlace) {
            String unit = reading.unit(input);
            return !unit.isEmpty() && !isDegrees(unit);
        }
        return property != reading.label() && property != MinimalDrawing.LABEL && property != captionSize
                || input.get(showCaption);
    }

    Block measure(StyleInput input) {
        return new Block(input, reading.text(input));
    }

    /** The same block with another value, to find out how much room it needs. */
    Block measure(StyleInput input, String value) {
        return new Block(input, value);
    }

    /** Small numbers of a scale. */
    Lettering scaleFont(StyleInput input, double size) {
        return Lettering.of(input.get(font), size);
    }

    private static boolean isDegrees(String unit) {
        return unit.startsWith("°");
    }

    /** The text at one moment, measured. */
    final class Block {
        final double valueWidth;
        final double valueHeight;
        final double captionWidth;
        /** 0 when there is no caption. */
        final double captionHeight;
        final double width;
        final double height;
        private final StyleInput input;
        private final String value;
        private final String unit;
        private final String caption;
        private final Lettering valueFont;
        private final Lettering unitFont;
        private final Lettering captionFont;
        private final double sideSpace;
        private final double unitX;

        private Block(StyleInput input, String value) {
            this.input = input;
            this.value = value;
            unit = reading.unit(input);
            caption = input.get(showCaption) ? input.get(reading.label()) : "";
            double size = input.get(valueSize);
            valueFont = Lettering.of(input.get(font), size);
            unitFont = Lettering.of(input.get(font), isDegrees(unit) ? size : size * 0.42);
            captionFont = Lettering.of(input.get(font), input.get(captionSize)).spaced(0.05);
            sideSpace = SIDE_SPACE * size;
            unitX = valueFont.width(value) + (isDegrees(unit) ? 0 : size * 0.09);
            valueWidth = unit.isEmpty() ? valueFont.width(value) - 2 * sideSpace
                    : unitX + unitFont.width(unit) - sideSpace;
            valueHeight = valueFont.capitalHeight();
            captionWidth = captionFont.width(caption);
            captionHeight = caption.isEmpty() ? 0 : captionFont.capitalHeight();
            width = Math.max(valueWidth, captionWidth);
            height = valueHeight + (caption.isEmpty() ? 0 : captionHeight + CAPTION_GAP);
        }

        /** @param side 0 lines both rows up on the left of the room, 1 on the right, and 0.5 centres them */
        void draw(Graphics2D g, double x, double top, double room, double side) {
            drawCaption(g, x + (room - captionWidth) * side, top + captionHeight, captionWidth);
            drawValue(g, x + (room - valueWidth) * side, top + height);
        }

        void drawValue(Graphics2D g, double x, double baseline) {
            drawValue(g, x, baseline, input.color(MinimalDrawing.TEXT));
        }

        void drawValue(Graphics2D g, double x, double baseline, Color color) {
            // A raised unit stands higher than the value, but moves together with it.
            Graphics2D part = Drawing.unflipped(g, x, valueWidth);
            valueFont.draw(part, value, x - sideSpace, baseline, color);
            boolean raised = input.get(unitPlace).equals("Raised") && !isDegrees(unit);
            unitFont.draw(part, unit, x - sideSpace + unitX,
                    raised ? baseline - valueHeight + unitFont.capitalHeight() : baseline, color);
            part.dispose();
        }

        /** Long captions shrink until they fit into the room. */
        void drawCaption(Graphics2D g, double x, double baseline, double room) {
            Lettering fitting = captionWidth <= room ? captionFont
                    : Lettering.of(input.get(font), input.get(captionSize) * Math.max(0.1, room / captionWidth))
                            .spaced(0.05);
            fitting.draw(g, caption, x, baseline, input.color(MinimalDrawing.LABEL));
        }
    }
}
