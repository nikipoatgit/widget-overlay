package com.nikipo.ardupilotoverlay.overlay.style.broadcast;

import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.Limits;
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

/** A wide caption with a coloured bar at its side, and a progress line between the ends of the scale. */
final class BroadcastLowerThirdStyle extends BroadcastStyle {

    private static final String ID = "broadcastLowerThird";
    private static final NumberProperty WIDTH =
            new NumberProperty(key(ID, "width"), "Width", 400.0, 200, 1800, 20, Section.LAYOUT);
    private static final NumberProperty BAR =
            new NumberProperty(key(ID, "bar"), "Side bar width", 12.0, 0, 80, 2, Section.DETAILS);
    private static final NumberProperty LINE =
            new NumberProperty(key(ID, "line"), "Progress line width", 8.0, 2, 30, 1, Section.DETAILS);
    private static final FlagProperty SHOW_LINE =
            new FlagProperty(key(ID, "showLine"), "Progress line", true, Section.DETAILS);
    private static final FlagProperty SHOW_ENDS =
            new FlagProperty(key(ID, "showEnds"), "Numbers at the ends", true, Section.SCALE);

    private static final double SPACE = 20;
    private static final double ROW = 36;
    private static final double END_GAP = 12;

    private final Limits limits;
    private final BroadcastFill fill;
    private final ChoiceProperty side;

    BroadcastLowerThirdStyle(Subject subject) {
        super(ID, "Lower third", subject, Broadcast.PANEL, "#ffffffff", 60, 30);
        limits = new Limits(subject);
        fill = new BroadcastFill(subject);
        side = new ChoiceProperty(key(ID, "side"), "Bar side", subject.right() ? "Right" : "Left",
                List.of("Left", "Right"), Section.DETAILS);
    }

    @Override
    protected List<StyleProperty<?>> styleProperties() {
        List<StyleProperty<?>> all =
                new ArrayList<>(List.of(WIDTH, side, BAR, SHOW_LINE, LINE, SHOW_ENDS, Drawing.TRACK));
        all.addAll(limits.properties());
        all.addAll(fill.properties());
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        if (property == accent || property == side) {
            return input.get(BAR) > 0;
        }
        boolean ofLine = property == LINE || property == SHOW_ENDS || property == Drawing.TRACK
                || fill.owns(property) || limits.properties().contains(property);
        return !ofLine || input.get(SHOW_LINE);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        // Keeps some room for the label beside a long number.
        double least = input.get(BAR) + figure(input).width() + 3 * SPACE + 130;
        return new Size(Math.max(input.get(WIDTH), least), textHeight(input) + (input.get(SHOW_LINE) ? ROW : 0));
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        Size size = contentSize(input);
        double bar = input.get(BAR);
        boolean right = input.get(side).equals("Right");
        block(g, input, right ? size.width() - bar : 0, 0, bar, size.height(), input.color(accent));

        double left = (right ? 0 : bar) + SPACE;
        double width = size.width() - bar - 2 * SPACE;
        double textHeight = textHeight(input);
        BroadcastFigure figure = figure(input);
        String label = label(input);
        Lettering caption = caption(input).fitting(label, width - figure.width() - SPACE);
        // Label and value stand on the same line.
        double baseline = (textHeight + figure.font().capitalHeight()) / 2;
        caption.draw(g, label, left, baseline, input.color(labelColor));
        figure.draw(g, left, textHeight / 2, width, 1, input.color(textColor()), input.color(textColor()));
        if (input.get(SHOW_LINE)) {
            paintLine(g, input, left, width, textHeight + 6);
        }
    }

    private void paintLine(Graphics2D g, StyleInput input, double left, double width, double middle) {
        double start = left;
        double length = width;
        if (input.get(SHOW_ENDS)) {
            Lettering numbers = Lettering.of(input.get(font), 21);
            String min = end(input, 0);
            String max = end(input, 1);
            Color color = input.color(labelColor);
            Broadcast.text(g, numbers, min, left, middle, color);
            Broadcast.text(g, numbers, max, left + width - numbers.width(max), middle, color);
            start += numbers.width(min) + END_GAP;
            length -= numbers.width(min) + numbers.width(max) + 2 * END_GAP;
        }
        double line = input.get(LINE);
        Broadcast.fill(g, start, middle - line / 2, length, line, input.color(Drawing.TRACK));
        double value = subject.number().value(input);
        if (Double.isFinite(value)) {
            double fraction = limits.fraction(input, value);
            Broadcast.fill(g, start, middle - line / 2, length * fraction, line, fill.color(input, fraction));
        }
    }

    private String end(StyleInput input, double fraction) {
        return Limits.number(limits.valueAt(input, fraction));
    }

    private double textHeight(StyleInput input) {
        return figure(input).font().capitalHeight() + 2 * SPACE;
    }
}
