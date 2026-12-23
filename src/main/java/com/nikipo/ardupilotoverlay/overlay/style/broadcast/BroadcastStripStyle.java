package com.nikipo.ardupilotoverlay.overlay.style.broadcast;

import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ChoiceProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Graphics2D;
import java.util.List;

/** One flat line: a coloured block with the label, then a dark block with the value. */
final class BroadcastStripStyle extends BroadcastStyle {

    private static final String ID = "broadcastStrip";
    private static final NumberProperty HEIGHT =
            new NumberProperty(key(ID, "height"), "Height", 58.0, 30, 200, 2, Section.LAYOUT);
    private static final NumberProperty VALUE_WIDTH =
            new NumberProperty(key(ID, "valueWidth"), "Value block: least width", 130.0, 0, 800, 10, Section.LAYOUT);

    private static final double SPACE = 18;
    private static final double BAR = 8;

    private final ChoiceProperty side;

    BroadcastStripStyle(Subject subject) {
        super(ID, "Label strip", subject, Broadcast.PANEL, "#ffffffff", 44, 27);
        side = new ChoiceProperty(key(ID, "side"), "Label side", subject.right() ? "Right" : "Left",
                List.of("Left", "Right"), Section.DETAILS);
    }

    @Override
    protected List<StyleProperty<?>> styleProperties() {
        return List.of(SHOW_LABEL, HEIGHT, VALUE_WIDTH, side);
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return input.get(SHOW_LABEL)
                || property != reading.label() && property != labelColor && property != labelSize;
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(labelWidth(input) + valueWidth(input), height(input));
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        double height = height(input);
        double labelWidth = labelWidth(input);
        double valueWidth = valueWidth(input);
        boolean right = input.get(side).equals("Right");
        double labelX = right ? valueWidth : 0;

        block(g, input, labelX, 0, labelWidth, height, input.color(accent));
        if (input.get(SHOW_LABEL)) {
            Broadcast.text(g, caption(input), label(input), labelX + SPACE, height / 2, input.color(labelColor));
        }
        figure(input).draw(g, right ? 0 : labelWidth, height / 2, valueWidth, 0.5,
                input.color(textColor()), input.color(textColor()));
    }

    /** Without a label a narrow bar remains. */
    private double labelWidth(StyleInput input) {
        return input.get(SHOW_LABEL) ? caption(input).width(label(input)) + 2 * SPACE : BAR;
    }

    private double valueWidth(StyleInput input) {
        return Math.max(input.get(VALUE_WIDTH), figure(input).width() + 2 * SPACE);
    }

    private double height(StyleInput input) {
        return Broadcast.height(input.get(HEIGHT), Math.max(figure(input).font().capitalHeight(),
                input.get(SHOW_LABEL) ? caption(input).capitalHeight() : 0));
    }
}
