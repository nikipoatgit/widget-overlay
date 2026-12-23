package com.nikipo.ardupilotoverlay.overlay.style.minimal;

import com.nikipo.ardupilotoverlay.overlay.style.BaseStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Limits;
import com.nikipo.ardupilotoverlay.overlay.style.NumberReading;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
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

/** Value and label above a hairline that is thicker up to the value. */
final class BarStyle extends BaseStyle {

    private static final String ID = "bar";
    private static final NumberProperty LENGTH = new NumberProperty("bar.length", "Length", 360.0, 100, 1600, 20,
            Section.LAYOUT);
    private static final NumberProperty THICKNESS = new NumberProperty("bar.thickness", "Bar height", 6.0, 2, 60, 1,
            Section.DETAILS);
    private static final NumberProperty TRACK_THICKNESS = new NumberProperty(key(ID, "trackThickness"),
            "Unfilled height", 2.0, 1, 60, 1, Section.DETAILS);
    private static final FlagProperty MARKER = new FlagProperty(key(ID, "marker"), "Marker", true, Section.DETAILS);
    private static final NumberProperty MARKER_HEIGHT = new NumberProperty(key(ID, "markerHeight"), "Marker height",
            20.0, 4, 80, 2, Section.DETAILS);
    private static final ColorProperty MARKER_COLOR = new ColorProperty(key(ID, "markerColor"), "Marker",
            "#ffffffff", Section.COLORS);

    private static final double MARKER_WIDTH = 4;
    private static final double TEXT_GAP = 12;
    private static final double CAPTION_GAP = 16;

    private final NumberReading reading;
    private final MinimalText text;
    private final Limits limits;
    private final MinimalFill fill;
    private final ChoiceProperty align;
    private final boolean fromZero;

    BarStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Hairline", PanelLook.none());
        this.reading = subject.number();
        this.text = new MinimalText(ID, subject, 52, false);
        this.limits = new Limits(subject);
        this.fill = new MinimalFill(subject);
        this.align = MinimalDrawing.align(ID, subject);
        this.fromZero = subject.kind() == Subject.Kind.CLIMB;
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(text.properties());
        all.addAll(limits.properties());
        all.addAll(fill.properties());
        all.addAll(List.of(LENGTH, align, MinimalDrawing.TRACK, THICKNESS, TRACK_THICKNESS, MARKER, MARKER_HEIGHT,
                MARKER_COLOR));
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return text.applies(property, input)
                && (property != MARKER_HEIGHT && property != MARKER_COLOR || input.get(MARKER));
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(input.get(LENGTH), text.measure(input).valueHeight + TEXT_GAP + barHeight(input));
    }

    /** Height of the thickest part of the bar. */
    private static double barHeight(StyleInput input) {
        double line = Math.max(input.get(THICKNESS), input.get(TRACK_THICKNESS));
        return input.get(MARKER) ? Math.max(line, input.get(MARKER_HEIGHT)) : line;
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        double length = input.get(LENGTH);
        paintText(g, text.measure(input), length, input.get(align).equals("Right"));

        double middle = contentSize(input).height() - barHeight(input) / 2;
        paintLine(g, 0, length, middle, input.get(TRACK_THICKNESS), input.color(MinimalDrawing.TRACK));
        double value = reading.value(input);
        if (!Double.isFinite(value)) {
            return;
        }
        double fraction = limits.fraction(input, value);
        double end = length * fraction;
        double start = fromZero ? length * limits.fraction(input, 0) : 0;
        paintLine(g, Math.min(start, end), Math.max(start, end), middle, input.get(THICKNESS),
                fill.of(input, fraction));
        if (input.get(MARKER)) {
            double x = Math.max(MARKER_WIDTH / 2, Math.min(length - MARKER_WIDTH / 2, end));
            g.setColor(input.color(MARKER_COLOR));
            g.fill(new Rectangle2D.Double(x - MARKER_WIDTH / 2, middle - input.get(MARKER_HEIGHT) / 2,
                    MARKER_WIDTH, input.get(MARKER_HEIGHT)));
        }
    }

    /** The value stands on the outer side, and the label at the other end of the line. */
    private static void paintText(Graphics2D g, MinimalText.Block block, double length, boolean right) {
        double room = Math.max(0, length - block.valueWidth - CAPTION_GAP);
        double captionWidth = Math.min(room, block.captionWidth);
        block.drawValue(g, right ? length - block.valueWidth : 0, block.valueHeight);
        block.drawCaption(g, right ? 0 : length - captionWidth, block.valueHeight, room);
    }

    private static void paintLine(Graphics2D g, double from, double to, double middle, double thickness, Color color) {
        g.setColor(color);
        g.fill(new Rectangle2D.Double(from, middle - thickness / 2, to - from, thickness));
    }
}
