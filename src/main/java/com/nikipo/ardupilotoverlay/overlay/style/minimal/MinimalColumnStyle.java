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

/** A thin upright line on which the number moves up and down with the value. */
final class MinimalColumnStyle extends BaseStyle {

    private static final String ID = "minimalColumn";
    private static final NumberProperty HEIGHT = new NumberProperty(key(ID, "height"), "Height", 200.0, 60, 900, 10,
            Section.LAYOUT);
    private static final NumberProperty THICKNESS = new NumberProperty(key(ID, "thickness"), "Filled thickness",
            6.0, 1, 40, 1, Section.DETAILS);
    private static final NumberProperty TRACK_THICKNESS = new NumberProperty(key(ID, "trackThickness"),
            "Unfilled thickness", 2.0, 1, 40, 1, Section.DETAILS);
    private static final NumberProperty MARKER = new NumberProperty(key(ID, "marker"), "Marker length", 22.0, 4, 80, 2,
            Section.DETAILS);
    private static final ColorProperty MARKER_COLOR = new ColorProperty(key(ID, "markerColor"), "Marker",
            "#ffffffff", Section.COLORS);
    private static final FlagProperty MARKS = new FlagProperty(key(ID, "marks"), "Scale marks", true, Section.SCALE);
    private static final NumberProperty DIVISIONS = new NumberProperty(key(ID, "divisions"), "Scale divisions",
            4.0, 1, 20, 1, Section.SCALE);

    private static final double MARK_LENGTH = 10;
    private static final double TEXT_GAP = 14;
    private static final double CAPTION_GAP = 10;

    private final NumberReading reading;
    private final MinimalText text;
    private final Limits limits;
    private final MinimalFill fill;
    private final ChoiceProperty align;
    private final boolean fromZero;

    MinimalColumnStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Moving number", PanelLook.none());
        this.reading = subject.number();
        this.text = new MinimalText(ID, subject, 50, false);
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
        all.addAll(List.of(HEIGHT, align, MinimalDrawing.TRACK, MARKER_COLOR, THICKNESS, TRACK_THICKNESS, MARKER,
                MARKS, DIVISIONS));
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return text.applies(property, input) && (property != DIVISIONS || input.get(MARKS));
    }

    @Override
    protected Size contentSize(StyleInput input) {
        MinimalText.Block block = text.measure(input);
        // Room for the longest number, so the widget keeps its width.
        int decimals = input.get(reading.decimals()).intValue();
        double textWidth = block.valueWidth;
        for (int end = 0; end <= 1; end++) {
            String longest = NumberReading.format(limits.valueAt(input, end), decimals);
            textWidth = Math.max(textWidth, text.measure(input, longest).valueWidth);
        }
        return new Size(Math.max(block.captionWidth, input.get(MARKER) + TEXT_GAP + textWidth),
                lineTop(block) + input.get(HEIGHT) + block.valueHeight / 2);
    }

    /** The number is centred on the marker, so it needs room above the line. */
    private static double lineTop(MinimalText.Block block) {
        return (block.captionHeight > 0 ? block.captionHeight + CAPTION_GAP : 0) + block.valueHeight / 2;
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        MinimalText.Block block = text.measure(input);
        double width = contentSize(input).width();
        double height = input.get(HEIGHT);
        double markerLength = input.get(MARKER);
        boolean right = input.get(align).equals("Right");
        block.drawCaption(g, right ? width - block.captionWidth : 0, block.captionHeight, block.captionWidth);

        double line = right ? width - markerLength / 2 : markerLength / 2;
        double top = lineTop(block);
        paintTrack(g, input, line, top, height);

        double value = reading.value(input);
        boolean known = Double.isFinite(value);
        double fraction = limits.fraction(input, value);
        double y = known ? top + height * (1 - fraction) : top + height / 2;
        if (known) {
            double start = top + height * (1 - (fromZero ? limits.fraction(input, 0) : 0));
            fillBox(g, line, (start + y) / 2, input.get(THICKNESS), Math.abs(start - y), fill.of(input, fraction));
            fillBox(g, line, y, markerLength, 4, input.color(MARKER_COLOR));
        }
        double offset = markerLength + TEXT_GAP;
        block.drawValue(g, right ? width - offset - block.valueWidth : offset, y + block.valueHeight / 2);
    }

    private void paintTrack(Graphics2D g, StyleInput input, double line, double top, double height) {
        Color color = input.color(MinimalDrawing.TRACK);
        fillBox(g, line, top + height / 2, input.get(TRACK_THICKNESS), height, color);
        if (input.get(MARKS)) {
            int divisions = input.get(DIVISIONS).intValue();
            for (int i = 0; i <= divisions; i++) {
                fillBox(g, line, top + height * i / divisions, MARK_LENGTH, 2, color);
            }
            if (fromZero) {
                fillBox(g, line, top + height * (1 - limits.fraction(input, 0)), 2 * MARK_LENGTH, 2, color);
            }
        }
    }

    private static void fillBox(Graphics2D g, double x, double y, double width, double height, Color color) {
        g.setColor(color);
        g.fill(new Rectangle2D.Double(x - width / 2, y - height / 2, width, height));
    }
}
