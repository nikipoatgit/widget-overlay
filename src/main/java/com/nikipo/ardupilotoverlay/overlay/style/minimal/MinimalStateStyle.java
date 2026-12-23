package com.nikipo.ardupilotoverlay.overlay.style.minimal;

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
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ChoiceProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/** A large word below its label, with a small mark: a ring in normal states, and a coloured dot in all others. */
final class MinimalStateStyle extends BaseStyle {

    private static final String ID = "minimalState";
    private static final StateColors COLORS = new StateColors("#ffffffff", "#ffffffff", "#5eead4ff",
            MinimalDrawing.WARNING, MinimalDrawing.BAD);
    private static final ChoiceProperty MARK = new ChoiceProperty(key(ID, "mark"), "Show state as", "Dot",
            List.of("Dot", "Underline", "Coloured word"), Section.CONTENT);
    private static final NumberProperty MARK_SIZE = new NumberProperty(key(ID, "markSize"), "Dot size", 16.0, 6, 60, 1,
            Section.DETAILS);
    private static final NumberProperty LINE_WIDTH = new NumberProperty(key(ID, "lineWidth"), "Line thickness", 5.0,
            1, 20, 1, Section.DETAILS);

    private static final double DOT_GAP = 10;
    private static final double LINE_GAP = 14;

    private final StatusReading reading;
    private final MinimalText text;
    private final ChoiceProperty align;

    MinimalStateStyle(StyleCategory category, Subject subject) {
        super(category, ID, "State", PanelLook.none());
        this.reading = subject.status();
        this.text = new MinimalText(ID, subject, 60, false);
        this.align = MinimalDrawing.align(ID, subject);
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(text.properties());
        all.addAll(COLORS.properties());
        all.addAll(List.of(MARK, align, MARK_SIZE, LINE_WIDTH));
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        if (property == MARK_SIZE) {
            return has(input, "Dot");
        }
        if (property == LINE_WIDTH) {
            return has(input, "Underline");
        }
        return text.applies(property, input) && (property != MinimalDrawing.TEXT || !has(input, "Coloured word"));
    }

    private static boolean has(StyleInput input, String mark) {
        return input.get(MARK).equals(mark);
    }

    /** Room the dot takes in front of the label, or of the word if there is no label. */
    private static double dotRoom(StyleInput input, boolean labelled) {
        return has(input, "Dot") ? input.get(MARK_SIZE) + (labelled ? DOT_GAP : 2 * DOT_GAP) : 0;
    }

    @Override
    protected Size contentSize(StyleInput input) {
        MinimalText.Block block = text.measure(input);
        boolean labelled = block.captionHeight > 0;
        double room = dotRoom(input, labelled);
        double width = labelled ? Math.max(block.valueWidth, block.captionWidth + room) : block.valueWidth + room;
        return new Size(width, block.height + (has(input, "Underline") ? LINE_GAP + input.get(LINE_WIDTH) : 0));
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        MinimalText.Block block = text.measure(input);
        Size size = contentSize(input);
        double side = input.get(align).equals("Right") ? 1 : 0;
        boolean labelled = block.captionHeight > 0;
        double room = dotRoom(input, labelled);
        Color color = COLORS.of(input, reading.level(input));

        double captionX = (size.width() - block.captionWidth - room) * side;
        double valueX = (size.width() - block.valueWidth - (labelled ? 0 : room)) * side;
        block.drawCaption(g, captionX + room, block.captionHeight, block.captionWidth);
        block.drawValue(g, valueX + (labelled ? 0 : room), block.height,
                has(input, "Coloured word") ? color : input.color(MinimalDrawing.TEXT));

        if (has(input, "Dot")) {
            double y = labelled ? block.captionHeight / 2 : block.height / 2;
            paintDot(g, input, (labelled ? captionX : valueX) + input.get(MARK_SIZE) / 2, y, color);
        } else if (has(input, "Underline")) {
            g.setColor(color);
            g.fill(new Rectangle2D.Double(0, size.height() - input.get(LINE_WIDTH), size.width(),
                    input.get(LINE_WIDTH)));
        }
    }

    private void paintDot(Graphics2D g, StyleInput input, double x, double y, Color color) {
        double size = input.get(MARK_SIZE);
        if (reading.level(input) == StatusReading.Level.NEUTRAL) {
            double line = size / 5;
            Drawing.line(g, new Ellipse2D.Double(x - (size - line) / 2, y - (size - line) / 2,
                    size - line, size - line), color, line);
        } else {
            MinimalDrawing.dot(g, x, y, size, color);
        }
    }
}
