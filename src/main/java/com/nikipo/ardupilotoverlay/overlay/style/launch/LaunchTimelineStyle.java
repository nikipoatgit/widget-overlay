package com.nikipo.ardupilotoverlay.overlay.style.launch;

import com.nikipo.ardupilotoverlay.overlay.style.BaseStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.NumberReading;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ChoiceProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;

/** A thin line with dots, like the timeline of a launch; the value travels along it from dot to dot. */
final class LaunchTimelineStyle extends BaseStyle {

    private static final String ID = "launchTimeline";
    private static final NumberProperty LINE_WIDTH =
            new NumberProperty(key(ID, "lineWidth"), "Line width", 4.0, 1, 16, 1, Section.DETAILS);
    private static final NumberProperty DOT_SIZE =
            new NumberProperty(key(ID, "dotSize"), "Dot size", 11.0, 4, 30, 1, Section.DETAILS);
    private static final NumberProperty MARKER_SIZE =
            new NumberProperty(key(ID, "markerSize"), "Marker size", 18.0, 4, 50, 2, Section.DETAILS);
    private static final FlagProperty NUMBERS =
            new FlagProperty(key(ID, "numbers"), "Scale numbers", true, Section.SCALE);

    private static final double NUMBER_SIZE = 18;
    /** Room for the halo and for half a number at both ends of the line. */
    private static final double END = 18;
    private static final double VERTICAL_TEXT_WIDTH = 180;

    private final NumberReading reading;
    private final LaunchScale scale;
    private final LaunchText text = new LaunchText(ID, 44, 20);
    private final ChoiceProperty direction;
    private final NumberProperty length;
    private final NumberProperty divisions;

    LaunchTimelineStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Launch timeline", PanelLook.box(LaunchText.PLATE, 6, 16));
        this.reading = subject.number();
        this.scale = new LaunchScale(subject);
        // Climbing is easier to understand when up is up.
        this.direction = new ChoiceProperty(key(ID, "direction"), "Direction",
                scale.signed() ? "Upright" : "Level", List.of("Level", "Upright"), Section.LAYOUT);
        this.length = new NumberProperty(key(ID, "length"), "Line length", scale.signed() ? 200.0 : 400.0,
                120, 1500, 20, Section.LAYOUT);
        this.divisions = new NumberProperty(key(ID, "divisions"), "Scale divisions", (double) scale.divisions(),
                1, 20, 1, Section.SCALE);
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(reading.properties());
        all.addAll(text.properties());
        all.addAll(scale.properties());
        all.addAll(List.of(direction, length, divisions, NUMBERS, LINE_WIDTH, DOT_SIZE, MARKER_SIZE));
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return text.applies(property, input, reading, input.get(NUMBERS));
    }

    @Override
    protected Size contentSize(StyleInput input) {
        double along = input.get(length);
        return upright(input) ? new Size(lineOffset(input) + END + VERTICAL_TEXT_WIDTH, along)
                : new Size(along, lineOffset(input) + (input.get(NUMBERS) ? 40 : END));
    }

    /** Distance of the line from the left edge when it is upright, and from the top otherwise. */
    private double lineOffset(StyleInput input) {
        if (upright(input)) {
            return input.get(NUMBERS) ? 62 : END;
        }
        return text.valueFont(input).capitalHeight() + 30;
    }

    private boolean upright(StyleInput input) {
        return input.get(direction).equals("Upright");
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        paintLine(g, input);
        if (upright(input)) {
            double x = lineOffset(input) + 2 * END;
            double middle = input.get(length) / 2;
            double half = text.valueFont(input).capitalHeight() / 2;
            double room = VERTICAL_TEXT_WIDTH - END;
            text.paintLabel(g, input, reading, x, middle - half - 15, LaunchText.LEFT, room);
            text.paintValue(g, input, reading.text(input), reading.unit(input), scale.widest(input),
                    x, middle + half, LaunchText.LEFT, room);
        } else {
            double baseline = text.valueFont(input).capitalHeight();
            double half = input.get(length) / 2;
            text.paintLabel(g, input, reading, 0, baseline, LaunchText.LEFT, half - 10);
            text.paintValue(g, input, reading.text(input), reading.unit(input), scale.widest(input),
                    2 * half, baseline, LaunchText.RIGHT, half - 10);
        }
    }

    private void paintLine(Graphics2D g, StyleInput input) {
        Color track = input.color(Drawing.TRACK);
        Color fill = scale.color(input);
        double start = scale.start(input);
        double end = scale.end(input);
        Drawing.line(g, new Line2D.Double(point(input, 0), point(input, 1)), track, input.get(LINE_WIDTH));
        if (start != end) {
            Drawing.line(g, new Line2D.Double(point(input, start), point(input, end)), fill, input.get(LINE_WIDTH));
        }
        Lettering font = text.valueFont(input).resized(
                NUMBER_SIZE / text.valueFont(input).font().getSize2D());
        // Solid at the usual opacity of the track, so the line does not shine through.
        Color ahead = Drawing.faded(Drawing.mix(Color.BLACK, new Color(track.getRGB()), 0.6),
                Math.min(1, track.getAlpha() / 64.0));
        int count = input.get(divisions).intValue();
        for (int i = 0; i <= count; i++) {
            double fraction = (double) i / count;
            Point2D dot = point(input, fraction);
            boolean reached = fraction >= Math.min(start, end) && fraction <= Math.max(start, end)
                    && scale.hasValue(input);
            paintDot(g, dot, input.get(DOT_SIZE), reached ? fill : ahead);
            if (input.get(NUMBERS)) {
                String number = scale.numberAt(input, fraction);
                if (upright(input)) {
                    LaunchText.draw(g, font, number, dot.getX() - 20, dot.getY() + font.capitalHeight() / 2,
                            LaunchText.RIGHT, text.labelColor(input));
                } else {
                    font.drawCentered(g, number, dot.getX(), dot.getY() + 28, text.labelColor(input));
                }
            }
        }
        if (scale.hasValue(input)) {
            Point2D marker = point(input, end);
            paintDot(g, marker, input.get(MARKER_SIZE) * 1.8, Drawing.faded(fill, 0.3));
            paintDot(g, marker, input.get(MARKER_SIZE), fill);
        }
    }

    private Point2D point(StyleInput input, double fraction) {
        double along = END + (input.get(length) - 2 * END) * fraction;
        return upright(input) ? new Point2D.Double(lineOffset(input), input.get(length) - along)
                : new Point2D.Double(along, lineOffset(input));
    }

    private static void paintDot(Graphics2D g, Point2D center, double size, Color color) {
        g.setColor(color);
        g.fill(new Ellipse2D.Double(center.getX() - size / 2, center.getY() - size / 2, size, size));
    }
}
