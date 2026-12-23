package com.nikipo.ardupilotoverlay.overlay.style.broadcast;

import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Graphics2D;
import java.util.List;

/** Latitude and longitude in two stacked rows beside a coloured block with the label. */
final class BroadcastCoordinatesStyle extends BroadcastStyle {

    private static final String ID = "broadcastCoordinates";
    private static final NumberProperty ROW_HEIGHT =
            new NumberProperty(key(ID, "rowHeight"), "Row height", 44.0, 24, 160, 2, Section.LAYOUT);
    private static final FlagProperty NAMES =
            new FlagProperty(key(ID, "names"), "LAT and LON", true, Section.CONTENT);
    private static final ColorProperty NAME_COLOR =
            new ColorProperty(key(ID, "nameColor"), "LAT and LON", Broadcast.GREY_TEXT, Section.COLORS);
    private static final ColorProperty LINE =
            new ColorProperty(key(ID, "line"), "Line between rows", "#ffffff40", Section.COLORS);
    private static final double SPACE = 18;

    BroadcastCoordinatesStyle(Subject subject) {
        super(ID, "Coordinate rows", subject, Broadcast.PANEL, "#ffffffff", 34, 27);
    }

    @Override
    protected List<StyleProperty<?>> styleProperties() {
        return List.of(ROW_HEIGHT, NAMES, NAME_COLOR, LINE);
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return property != NAME_COLOR || input.get(NAMES);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        Lettering numbers = numbers(input);
        double text = Math.max(numbers.width(subject.position().latitude(input)),
                Math.max(numbers.width(subject.position().longitude(input)), numbers.width("000.000000° W")));
        return new Size(labelWidth(input) + nameWidth(input) + text + 2 * SPACE, 2 * rowHeight(input));
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        Size size = contentSize(input);
        double labelWidth = labelWidth(input);
        double row = rowHeight(input);
        block(g, input, 0, 0, labelWidth, size.height(), input.color(accent));
        Broadcast.text(g, caption(input), label(input), SPACE, row, input.color(labelColor));
        block(g, input, labelWidth, row - 1, size.width() - labelWidth, 2, input.color(LINE));
        paintRow(g, input, "LAT", subject.position().latitude(input), row / 2);
        paintRow(g, input, "LON", subject.position().longitude(input), row * 1.5);
    }

    private void paintRow(Graphics2D g, StyleInput input, String name, String text, double middle) {
        Lettering numbers = numbers(input);
        if (input.get(NAMES)) {
            Broadcast.text(g, names(input), name, labelWidth(input) + SPACE, middle, input.color(NAME_COLOR));
        }
        Broadcast.text(g, numbers, text, contentSize(input).width() - SPACE - numbers.width(text), middle,
                input.color(textColor()));
    }

    private double labelWidth(StyleInput input) {
        return caption(input).width(label(input)) + 2 * SPACE;
    }

    private double nameWidth(StyleInput input) {
        return input.get(NAMES) ? names(input).width("LON") + SPACE : 0;
    }

    private Lettering names(StyleInput input) {
        return Broadcast.caption(input.get(font), input.get(valueSize) * 0.72);
    }

    private Lettering numbers(StyleInput input) {
        return Lettering.of(input.get(font), input.get(valueSize));
    }

    private double rowHeight(StyleInput input) {
        return Broadcast.height(input.get(ROW_HEIGHT), numbers(input).capitalHeight());
    }
}
