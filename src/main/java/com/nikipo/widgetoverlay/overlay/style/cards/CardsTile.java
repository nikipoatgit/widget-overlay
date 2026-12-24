package com.nikipo.widgetoverlay.overlay.style.cards;

import com.nikipo.widgetoverlay.overlay.style.BaseStyle;
import com.nikipo.widgetoverlay.overlay.style.Drawing;
import com.nikipo.widgetoverlay.overlay.style.Lettering;
import com.nikipo.widgetoverlay.overlay.style.Reading;
import com.nikipo.widgetoverlay.overlay.widget.Section;
import com.nikipo.widgetoverlay.overlay.widget.StyleCategory;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;
import com.nikipo.widgetoverlay.overlay.widget.StyleProperty;
import com.nikipo.widgetoverlay.overlay.widget.StyleProperty.ChoiceProperty;
import com.nikipo.widgetoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.widgetoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/** What the cards share: a tile of a fixed size with a small label at the top left and a bold value below it. */
abstract class CardsTile extends BaseStyle {

    static final double WIDTH = 200;
    static final double WIDE = 336;
    static final double HEIGHT = 96;

    private static final double LABEL_TRACKING = 0.03;
    private static final double MIN_GAP = 10;
    /** Empty space beside a digit, as a fraction of its size. Without it, the value lines up with the label. */
    private static final double SIDE_SPACE = 0.045;

    final ColorProperty text;
    final ColorProperty label;
    final ChoiceProperty font;
    private final Reading reading;
    private final NumberProperty width;
    private final NumberProperty height;
    final NumberProperty valueSize;
    private final NumberProperty labelSize;

    CardsTile(String id, String name, Reading reading, CardsTheme theme, double width, double height,
              double valueSize) {
        super(StyleCategory.CARDS, id, name, theme.tile());
        this.reading = reading;
        this.text = Drawing.text(theme.text());
        this.label = Drawing.labelColor(theme.label());
        this.font = new ChoiceProperty(key(id, "font"), "Font", CardsTheme.FONT, Lettering.NAMES, Section.TEXT);
        this.width = new NumberProperty(key(id, "width"), "Card width", width, 120, 900, 10, Section.LAYOUT);
        this.height = new NumberProperty(key(id, "height"), "Card height", height, 60, 400, 10, Section.LAYOUT);
        this.valueSize = new NumberProperty(key(id, "valueSize"), "Largest value size", valueSize, 16, 200, 2,
                Section.TEXT);
        this.labelSize = new NumberProperty(key(id, "labelSize"), "Label size", 19.0, 10, 60, 1, Section.TEXT);
    }

    /** The settings that only this card has. */
    abstract List<StyleProperty<?>> cardProperties();

    /** Draws everything except label and value. */
    abstract void paintGraphic(Graphics2D g, StyleInput input, double width, double height);

    /** The part of the tile for label and value. */
    Rectangle2D textArea(StyleInput input, double width, double height) {
        return new Rectangle2D.Double(0, 0, width, height);
    }

    /** All texts that must fit at the same size, so that the text does not shrink and grow with the value. */
    List<String> fittingTexts(StyleInput input) {
        return List.of(reading.text(input));
    }

    @Override
    protected final List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(reading.properties());
        all.addAll(List.of(SHOW_LABEL, width, height, text, label, font, valueSize, labelSize));
        all.addAll(cardProperties());
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        if (property == label) {
            return input.get(SHOW_LABEL) || !reading.unit(input).isEmpty();
        }
        return property != reading.label() && property != labelSize || input.get(SHOW_LABEL);
    }

    @Override
    protected final Size contentSize(StyleInput input) {
        return new Size(input.get(width), input.get(height));
    }

    @Override
    protected final void paintContent(Graphics2D g, StyleInput input) {
        double w = input.get(width);
        double h = input.get(height);
        paintGraphic(g, input, w, h);
        paintText(g, input, textArea(input, w, h));
    }

    /** The label at the top and the value at the bottom of the area. */
    void paintText(Graphics2D g, StyleInput input, Rectangle2D area) {
        double labelHeight = paintLabel(g, input, area.getX(), area.getY(), area.getWidth());
        paintValue(g, input, area.getX(), area.getMaxY(), area.getWidth(), area.getHeight() - labelHeight, false);
    }

    /** Draws the label below a line and returns the height it needs, with the gap to the value. */
    final double paintLabel(Graphics2D g, StyleInput input, double x, double top, double room) {
        if (!input.get(SHOW_LABEL)) {
            return 0;
        }
        String words = input.get(reading.label());
        Lettering letters = small(input);
        double capital = letters.capitalHeight();
        letters.fitting(words, room).draw(g, words, x, top + capital, input.color(label));
        return capital + MIN_GAP;
    }

    /** The lettering of the label, also for other small text on the card. */
    final Lettering small(StyleInput input) {
        return Lettering.of(input.get(font), input.get(labelSize)).spaced(LABEL_TRACKING);
    }

    /** @param right whether x is the right end of the value instead of the left one */
    final void paintValue(Graphics2D g, StyleInput input, double x, double baseline, double roomWidth,
                          double roomHeight, boolean right) {
        String value = reading.text(input);
        String unit = reading.unit(input);
        double size = input.get(valueSize);
        double widest = valueWidth(input, value, unit, size);
        for (String other : fittingTexts(input)) {
            widest = Math.max(widest, valueWidth(input, other, unit, size));
        }
        double capital = Lettering.of(input.get(font), size).capitalHeight();
        // A large icon or label may leave no height at all.
        size *= Math.min(1, Math.min(roomWidth / widest, Math.max(12, roomHeight) / capital));

        double start = x;
        if (right) {
            start -= valueWidth(input, value, unit, size);
        } else if (!value.isEmpty() && Character.isDigit(value.charAt(0))) {
            start -= size * SIDE_SPACE;
        }
        valueLetters(input, size).drawWithUnit(g, value, start, baseline, input.color(text),
                unitLetters(input, unit, size), unit, unitGap(unit, size), input.color(degrees(unit) ? text : label));
    }

    private double valueWidth(StyleInput input, String value, String unit, double size) {
        double width = valueLetters(input, size).width(value);
        return unit.isEmpty() ? width : width + unitGap(unit, size) + unitLetters(input, unit, size).width(unit);
    }

    /** The degree sign belongs directly to its number, at the same size. */
    private static boolean degrees(String unit) {
        return unit.startsWith("°");
    }

    private static double unitGap(String unit, double size) {
        return degrees(unit) ? 0 : size * 0.12;
    }

    /** The equal widths of the digits leave wide gaps in large text, so letters move a little closer. */
    private Lettering valueLetters(StyleInput input, double size) {
        return Lettering.of(input.get(font), size).spaced(-0.03);
    }

    private Lettering unitLetters(StyleInput input, String unit, double size) {
        return Lettering.of(input.get(font), degrees(unit) ? size : size * 0.48);
    }
}
