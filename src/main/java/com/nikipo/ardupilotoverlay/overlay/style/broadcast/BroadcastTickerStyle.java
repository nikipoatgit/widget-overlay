package com.nikipo.ardupilotoverlay.overlay.style.broadcast;

import com.nikipo.ardupilotoverlay.overlay.style.BaseStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Compass;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ChoiceProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/** A news ticker of compass directions that runs behind a solid block with the heading. */
final class BroadcastTickerStyle extends BaseStyle {

    private static final String ID = "broadcastTicker";
    private static final ColorProperty NUMBERS =
            new ColorProperty(key(ID, "numbers"), "Numbers and marks", Broadcast.GREY_TEXT, Section.COLORS);
    private static final NumberProperty WIDTH =
            new NumberProperty(key(ID, "width"), "Width", 720.0, 240, 1800, 20, Section.LAYOUT);
    private static final NumberProperty HEIGHT =
            new NumberProperty(key(ID, "height"), "Height", 62.0, 40, 200, 2, Section.LAYOUT);
    private static final NumberProperty RANGE =
            new NumberProperty(key(ID, "range"), "Visible angle (°)", 150.0, 30, 360, 10, Section.SCALE);
    private static final ChoiceProperty EVERY =
            new ChoiceProperty(key(ID, "every"), "Name every (°)", "15", List.of("15", "30", "45", "90"),
                    Section.SCALE);
    private static final NumberProperty MARK_HEIGHT =
            new NumberProperty(key(ID, "marks"), "Mark height", 9.0, 0, 40, 1, Section.DETAILS);
    private static final NumberProperty VALUE_SIZE = Broadcast.valueSize(ID, 44);
    private static final NumberProperty NAME_SIZE =
            new NumberProperty(key(ID, "nameSize"), "Direction size", 32.0, 14, 100, 1, Section.TEXT);
    private static final ChoiceProperty FONT = Broadcast.font(ID);

    private static final double SPACE = 20;
    private static final int MARK_EVERY = 5;

    private final Subject subject;
    private final ColorProperty accent = Drawing.accent(Broadcast.BLUE);

    BroadcastTickerStyle(Subject subject) {
        super(Broadcast.CATEGORY, ID, "Heading ticker", Broadcast.PANEL);
        this.subject = subject;
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(subject.reading().properties());
        all.remove(subject.reading().label());
        all.addAll(List.of(WIDTH, HEIGHT, Drawing.TEXT, accent, NUMBERS, FONT, VALUE_SIZE, NAME_SIZE,
                RANGE, EVERY, MARK_HEIGHT));
        return all;
    }

    @Override
    protected Size contentSize(StyleInput input) {
        Lettering numbers = Lettering.of(input.get(FONT), input.get(VALUE_SIZE));
        Lettering names = Lettering.of(input.get(FONT), input.get(NAME_SIZE));
        double text = Math.max(numbers.capitalHeight(), names.capitalHeight() + input.get(MARK_HEIGHT));
        return new Size(input.get(WIDTH), Broadcast.height(input.get(HEIGHT), text));
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        double width = input.get(WIDTH);
        double height = contentSize(input).height();
        BroadcastFigure figure = BroadcastFigure.of(subject, input,
                Lettering.of(input.get(FONT), input.get(VALUE_SIZE)));
        double blockWidth = figure.width() + 2 * SPACE;
        double heading = subject.number().value(input);
        if (Double.isFinite(heading)) {
            Graphics2D strip = Drawing.unflipped(g, blockWidth, width - blockWidth);
            paintDirections(strip, input, heading, blockWidth);
            strip.dispose();
        }
        Broadcast.block(g, this, input, new Rectangle2D.Double(0, 0, blockWidth, height), input.color(accent));
        figure.draw(g, 0, height / 2, blockWidth, 0.5, input.color(Drawing.TEXT), input.color(Drawing.TEXT));
    }

    private void paintDirections(Graphics2D g, StyleInput input, double heading, double left) {
        double half = (input.get(WIDTH) - left) / 2;
        double middle = left + half;
        double height = contentSize(input).height();
        double marks = input.get(MARK_HEIGHT);
        double unitsPerDegree = 2 * half / input.get(RANGE);
        Drawing.pointer(g, middle, 12, 12, 180, input.color(accent));
        int every = Integer.parseInt(input.get(EVERY));
        int first = (int) Math.ceil((heading - half / unitsPerDegree) / MARK_EVERY) * MARK_EVERY;
        for (int degrees = first; degrees <= heading + half / unitsPerDegree; degrees += MARK_EVERY) {
            double x = (degrees - heading) * unitsPerDegree;
            if (Math.abs(x) > half - 2) {
                continue;
            }
            boolean named = degrees % every == 0;
            Broadcast.block(g, this, input, new Rectangle2D.Double(middle + x - 1.5, height - marks * (named ? 1.6 : 1),
                    3, marks * (named ? 1.6 : 1)), input.color(NUMBERS));
            if (named) {
                paintName(g, input, Compass.name(degrees), middle + x, (height - marks) / 2,
                        half - Math.abs(x));
            }
        }
    }

    private void paintName(Graphics2D g, StyleInput input, String name, double x, double y, double toEnd) {
        boolean direction = !Character.isDigit(name.charAt(0));
        double size = input.get(NAME_SIZE);
        Lettering font = Lettering.of(input.get(FONT), direction ? size : size * 0.75);
        double halfText = font.width(name) / 2;
        // Fades out before it reaches the ends, so names are never cut off.
        double room = toEnd - halfText - 4;
        if (room > 0) {
            font.drawCentered(g, name, x, y, Drawing.faded(
                    input.color(direction ? Drawing.TEXT : NUMBERS), Math.min(1, room / 14)));
        }
    }
}
