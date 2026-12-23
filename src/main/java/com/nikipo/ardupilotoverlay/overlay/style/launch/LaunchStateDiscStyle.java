package com.nikipo.ardupilotoverlay.overlay.style.launch;

import com.nikipo.ardupilotoverlay.overlay.style.BaseStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Icon;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.StatusReading;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

/** A state in the middle of a near-black disc, to stand in line with the launch dials. */
final class LaunchStateDiscStyle extends BaseStyle {

    private static final String ID = "launchStateDisc";
    private static final NumberProperty RING_WIDTH =
            new NumberProperty(key(ID, "ringWidth"), "Ring width", 6.0, 1, 24, 1, Section.DETAILS);
    private static final NumberProperty ICON_SIZE =
            new NumberProperty(key(ID, "iconSize"), "Icon size", 30.0, 0, 60, 2, Section.DETAILS);

    private static final double RADIUS = 87;

    private final StatusReading reading;
    private final Icon icon;
    private final LaunchText text = new LaunchText(ID, 42, 18);

    LaunchStateDiscStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Launch status disc", PanelLook.disc(LaunchText.PLATE, 6));
        this.reading = subject.status();
        this.icon = subject.icon();
    }

    /** Both sides look the same. */
    @Override
    protected boolean canFlip() {
        return false;
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(reading.properties());
        all.addAll(text.properties());
        all.addAll(LaunchStatusStyle.COLORS.properties());
        all.addAll(List.of(RING_WIDTH, ICON_SIZE));
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return text.applies(property, input, reading, input.get(ICON_SIZE) > 0);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(2 * RADIUS, 2 * RADIUS);
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        g.translate(RADIUS, RADIUS);
        double width = input.get(RING_WIDTH);
        double inside = RADIUS - width;
        Drawing.arc(g, RADIUS - width / 2, 0, 360, width, BasicStroke.CAP_BUTT,
                LaunchStatusStyle.ringColor(input, text, reading));
        String value = reading.text(input);
        LaunchText.fit(text.valueFont(input), 2 * inside - 22, value).drawCentered(g, value, 0, 2,
                text.textColor(input));
        text.paintLabel(g, input, reading, 0, -28, LaunchText.CENTER, 1.4 * inside);
        double size = input.get(ICON_SIZE);
        icon.draw(g, -size / 2, 46 - size / 2, size, text.labelColor(input));
    }
}
