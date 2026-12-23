package com.nikipo.ardupilotoverlay.overlay.style.broadcast;

import com.nikipo.ardupilotoverlay.overlay.style.BaseStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.StateColors;
import com.nikipo.ardupilotoverlay.overlay.style.StatusReading;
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
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/** A flat tag for a state: a dark block with a coloured bar at its side, or a solid block in the colour of the state. */
final class BadgeStyle extends BaseStyle {

    private static final StateColors COLORS = new StateColors("#e2e8f0ff", Broadcast.LIGHT_BLUE,
            "#3ddc97ff", "#ffc233ff", "#ff7a70ff");
    /** The key without a prefix is older than this look. */
    private static final ChoiceProperty FONT =
            new ChoiceProperty("font", "Font", "Saira", Lettering.NAMES, Section.TEXT);
    private static final ColorProperty LABEL_COLOR = Drawing.labelColor(Broadcast.GREY_TEXT);

    private static final double SPACE = 20;
    private static final double ROW_GAP = 13;

    private final StatusReading reading;
    private final boolean filled;
    private final ColorProperty textColor;
    private final FlagProperty showLabel;
    private final NumberProperty height;
    private final NumberProperty wordWidth;
    private final NumberProperty bar;
    private final NumberProperty valueSize;
    private final NumberProperty labelSize;

    /** @param filled whether the whole block of the state is coloured, instead of only a bar */
    BadgeStyle(Subject subject, boolean filled) {
        this(subject, filled, filled ? "filledBadge" : "badge");
    }

    private BadgeStyle(Subject subject, boolean filled, String id) {
        super(Broadcast.CATEGORY, id, filled ? "Solid tag" : "Side bar tag", Broadcast.PANEL);
        this.reading = subject.status();
        this.filled = filled;
        textColor = new ColorProperty(key(id, "text"), "Text", filled ? "#0e131bff" : "#ffffffff", Section.COLORS);
        showLabel = new FlagProperty("showLabel", "Show label", true, Section.CONTENT);
        height = new NumberProperty(key(id, "height"), "Height", filled ? 58.0 : 100.0, 30, 240, 2, Section.LAYOUT);
        wordWidth = new NumberProperty(key(id, "width"), "Least width of the state", 150.0, 0, 800, 10, Section.LAYOUT);
        bar = new NumberProperty(key(id, "bar"), "Side bar width", 12.0, 2, 80, 2, Section.DETAILS);
        valueSize = Broadcast.valueSize(id, filled ? 40 : 46);
        labelSize = Broadcast.labelSize(id, filled ? 27 : 25);
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(reading.properties());
        all.addAll(List.of(showLabel, height, wordWidth, textColor, LABEL_COLOR));
        all.addAll(COLORS.properties());
        all.addAll(List.of(FONT, valueSize, labelSize));
        if (!filled) {
            all.add(bar);
        }
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return input.get(showLabel)
                || property != reading.label() && property != LABEL_COLOR && property != labelSize;
    }

    @Override
    protected Size contentSize(StyleInput input) {
        double label = labelWidth(input);
        return new Size(filled ? label + (label > 0 ? 2 * SPACE : 0) + wordWidth(input)
                : input.get(bar) + Math.max(label + 2 * SPACE, wordWidth(input)),
                Broadcast.height(input.get(height), textHeight(input)));
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        Size size = contentSize(input);
        Color state = COLORS.of(input, reading.level(input));
        double middle = size.height() / 2;
        Lettering words = words(input);
        String word = reading.text(input);
        if (filled) {
            double left = size.width() - wordWidth(input);
            Broadcast.block(g, this, input, new Rectangle2D.Double(left, 0, wordWidth(input), size.height()), state);
            Broadcast.text(g, caption(input), label(input), SPACE, middle, input.color(LABEL_COLOR));
            words.drawCentered(g, word, left + wordWidth(input) / 2, middle, input.color(textColor));
            return;
        }
        double barWidth = input.get(bar);
        Broadcast.block(g, this, input, new Rectangle2D.Double(0, 0, barWidth, size.height()), state);
        double shift = input.get(showLabel) ? (caption(input).capitalHeight() + ROW_GAP) / 2 : 0;
        if (shift > 0) {
            Broadcast.text(g, caption(input), label(input), barWidth + SPACE,
                    middle - (words.capitalHeight() + ROW_GAP) / 2, input.color(LABEL_COLOR));
        }
        Broadcast.text(g, words, word, barWidth + SPACE, middle + shift, input.color(textColor));
    }

    private String label(StyleInput input) {
        return input.get(showLabel) ? input.get(reading.label()) : "";
    }

    private double labelWidth(StyleInput input) {
        return caption(input).width(label(input));
    }

    private double wordWidth(StyleInput input) {
        return Math.max(input.get(wordWidth), words(input).width(reading.text(input)) + 2 * SPACE);
    }

    private Lettering words(StyleInput input) {
        return Broadcast.caption(input.get(FONT), input.get(valueSize));
    }

    private Lettering caption(StyleInput input) {
        return Broadcast.caption(input.get(FONT), input.get(labelSize));
    }

    private double textHeight(StyleInput input) {
        double word = words(input).capitalHeight();
        double label = input.get(showLabel) ? caption(input).capitalHeight() : 0;
        return filled ? Math.max(word, label) : word + label + ROW_GAP;
    }
}
