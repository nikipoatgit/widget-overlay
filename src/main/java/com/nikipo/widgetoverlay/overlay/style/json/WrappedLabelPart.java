package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.style.Lettering;
import com.nikipo.widgetoverlay.overlay.style.Reading;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;
import com.nikipo.widgetoverlay.overlay.widget.WidgetStyle.Size;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.List;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;

/** The label in one line, or in two if it is wider than the room. Lines that are still too wide get smaller. */
final class WrappedLabelPart implements Part {

    /** The space at which the label is divided. */
    private enum Split {
        FIRST, MIDDLE
    }

    private final Reading reading;
    private final Typeface typeface;
    private final ToDoubleFunction<StyleInput> size;
    private final Function<StyleInput, Color> color;
    private final ToDoubleFunction<StyleInput> room;
    private final Split split;
    private final boolean sameSize;
    private final double lineHeight;
    private final Function<StyleInput, Double> align;

    WrappedLabelPart(Fields fields) {
        reading = fields.reading();
        typeface = Typeface.read(fields);
        size = fields.number("size");
        color = fields.color("color");
        room = fields.numberFrom(1, "room");
        split = fields.word("split", Split.class);
        // Whether both lines get smaller when only one is too wide.
        sameSize = fields.has("sameSize") && fields.flag("sameSize");
        // From one line to the next. With "sameSize" compared to the capital letters, otherwise to "size".
        lineHeight = fields.constant("lineHeight");
        align = Parts.align(fields);
    }

    /** The lines at one moment. */
    private record Lines(List<String> texts, List<Lettering> fonts, double distance, Size size) {
    }

    private Lines lines(StyleInput input) {
        double wanted = size.applyAsDouble(input);
        double most = room.applyAsDouble(input);
        Lettering full = typeface.of(input, wanted);
        List<String> texts = divided(input.get(reading.label()), full, most);
        List<Lettering> fonts = texts.stream().map(text -> full.fitting(text, most)).toList();
        if (sameSize) {
            Lettering smallest = fonts.getFirst().capitalHeight() < fonts.getLast().capitalHeight()
                    ? fonts.getFirst() : fonts.getLast();
            fonts = texts.stream().map(text -> smallest).toList();
        }
        double distance = texts.size() == 1 ? 0
                : lineHeight * (sameSize ? fonts.getLast().capitalHeight() : wanted);
        double width = 0;
        for (int i = 0; i < texts.size(); i++) {
            width = Math.max(width, fonts.get(i).width(texts.get(i)));
        }
        double height = highest(fonts) + distance;
        return new Lines(texts, fonts, distance, new Size(width, height));
    }

    /** Keeps the point between the lines in the middle, whichever line is smaller. */
    private static double highest(List<Lettering> fonts) {
        return Math.max(fonts.getFirst().capitalHeight(), fonts.getLast().capitalHeight());
    }

    private List<String> divided(String text, Lettering font, double most) {
        int space = split == Split.FIRST ? text.indexOf(' ') : middleSpace(text);
        return space < 0 || font.width(text) <= most ? List.of(text)
                : List.of(text.substring(0, space), text.substring(space + 1));
    }

    /** The space closest to the middle, or -1. */
    private static int middleSpace(String text) {
        int before = text.lastIndexOf(' ', text.length() / 2);
        int after = text.indexOf(' ', text.length() / 2);
        return before < 0 || after >= 0 && after + before < text.length() ? after : before;
    }

    @Override
    public Size size(StyleInput input) {
        return input.get(reading.label()).isEmpty() ? POINT : lines(input).size;
    }

    @Override
    public void paint(Graphics2D g, StyleInput input) {
        Lines lines = lines(input);
        for (int i = 0; i < lines.texts.size(); i++) {
            Lettering font = lines.fonts.get(i);
            String text = lines.texts.get(i);
            // Lines of different size keep the distance between their middles.
            double middle = highest(lines.fonts) / 2 + i * lines.distance;
            double baseline = middle + font.capitalHeight() / 2;
            font.draw(g, text, (lines.size.width() - font.width(text)) * align.apply(input), baseline,
                    color.apply(input));
        }
    }
}
