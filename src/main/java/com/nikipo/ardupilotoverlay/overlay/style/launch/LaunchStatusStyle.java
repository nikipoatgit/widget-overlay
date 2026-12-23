package com.nikipo.ardupilotoverlay.overlay.style.launch;

import com.nikipo.ardupilotoverlay.overlay.style.BaseStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.StateColors;
import com.nikipo.ardupilotoverlay.overlay.style.StatusReading;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.util.ArrayList;
import java.util.List;

/** A state in plain capitals beside a small ring; how the ring is filled tells the kind of state without colour. */
final class LaunchStatusStyle extends BaseStyle {

    /** Colour is kept for states that need attention. */
    static final StateColors COLORS = new StateColors(LaunchText.WHITE, LaunchText.WHITE, LaunchText.WHITE,
            Drawing.WARNING, Drawing.BAD);

    private static final String ID = "launchStatus";
    private static final NumberProperty RING_SIZE =
            new NumberProperty(key(ID, "ringSize"), "Ring size", 38.0, 16, 120, 2, Section.LAYOUT);
    private static final NumberProperty RING_WIDTH =
            new NumberProperty(key(ID, "ringWidth"), "Ring width", 5.0, 2, 16, 1, Section.DETAILS);
    private static final NumberProperty GAP =
            new NumberProperty(key(ID, "gap"), "Space to the text", 18.0, 0, 80, 2, Section.LAYOUT);

    private static final double ROW_GAP = 13;

    private final StatusReading reading;
    private final LaunchText text = new LaunchText(ID, 42, 20);

    LaunchStatusStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Launch status", PanelLook.box(LaunchText.PLATE, 6, 18));
        this.reading = subject.status();
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(reading.properties());
        all.addAll(text.properties());
        all.addAll(COLORS.properties());
        all.addAll(List.of(RING_SIZE, GAP, RING_WIDTH));
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return text.applies(property, input, reading, false);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        double textWidth = Math.max(text.valueFont(input).width(reading.text(input)),
                text.labelFont(input).width(text.label(input, reading)));
        return new Size(input.get(RING_SIZE) + input.get(GAP) + textWidth,
                Math.max(input.get(RING_SIZE), labelHeight(input) + text.valueFont(input).capitalHeight()));
    }

    private double labelHeight(StyleInput input) {
        return text.showsLabel(input) ? text.labelFont(input).capitalHeight() + ROW_GAP : 0;
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        double height = contentSize(input).height();
        double valueHeight = text.valueFont(input).capitalHeight();
        double x = input.get(RING_SIZE) + input.get(GAP);
        double top = (height - labelHeight(input) - valueHeight) / 2;
        text.labelFont(input).draw(g, text.label(input, reading), x, top + text.labelFont(input).capitalHeight(),
                text.labelColor(input));
        text.valueFont(input).draw(g, reading.text(input), x, top + labelHeight(input) + valueHeight,
                text.textColor(input));
        g.translate(input.get(RING_SIZE) / 2, height / 2);
        paintRing(g, input);
    }

    /** Empty, dot, full, half full or crossed out. */
    private void paintRing(Graphics2D g, StyleInput input) {
        StatusReading.Level level = reading.level(input);
        Color color = ringColor(input, text, reading);
        double width = input.get(RING_WIDTH);
        double radius = (input.get(RING_SIZE) - width) / 2;
        Drawing.arc(g, radius, 0, 360, width, BasicStroke.CAP_BUTT, color);
        switch (level) {
            case NEUTRAL -> {
            }
            case AUTOMATIC -> g.fill(circle(radius * 0.45));
            case GOOD -> g.fill(circle(radius));
            case WARNING -> g.fill(new Arc2D.Double(-radius, -radius, 2 * radius, 2 * radius, 180, 180,
                    Arc2D.CHORD));
            case BAD -> g.draw(new Line2D.Double(-radius * 0.7, radius * 0.7, radius * 0.7, -radius * 0.7));
        }
    }

    static Color ringColor(StyleInput input, LaunchText text, StatusReading reading) {
        return input.value() == null ? Drawing.faded(text.labelColor(input), 0.5)
                : COLORS.of(input, reading.level(input));
    }

    private static Ellipse2D circle(double radius) {
        return new Ellipse2D.Double(-radius, -radius, 2 * radius, 2 * radius);
    }
}
