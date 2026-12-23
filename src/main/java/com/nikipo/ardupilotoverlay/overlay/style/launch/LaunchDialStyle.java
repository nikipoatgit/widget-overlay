package com.nikipo.ardupilotoverlay.overlay.style.launch;

import com.nikipo.ardupilotoverlay.overlay.style.BaseStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Icon;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.NumberReading;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.util.ArrayList;
import java.util.List;

/** A near-black disc with a thin ring that fills up, a hairline inside it and the number in the middle. */
final class LaunchDialStyle extends BaseStyle {

    private static final String ID = "launchDial";
    private static final NumberProperty RING_WIDTH =
            new NumberProperty(key(ID, "ringWidth"), "Ring width", 8.0, 2, 30, 1, Section.DETAILS);
    private static final NumberProperty SWEEP =
            new NumberProperty(key(ID, "sweep"), "Ring length (°)", 260.0, 90, 360, 10, Section.DETAILS);
    private static final FlagProperty INNER_RING =
            new FlagProperty(key(ID, "innerRing"), "Thin inner ring", true, Section.DETAILS);

    private static final double RADIUS = 104;
    /** Batteries and signals are companions of the main dials. */
    private static final double SMALL = 0.84;
    private static final double INNER_GAP = 7;
    private static final double VALUE_Y = 6;
    private static final double ICON_SIZE = 32;

    private final NumberReading reading;
    private final Icon icon;
    private final LaunchScale scale;
    private final LaunchText text = new LaunchText(ID, 62, 21);
    private final NumberProperty segments;
    private final FlagProperty showIcon;
    private final double factor;
    private final double middle;

    LaunchDialStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Launch dial", PanelLook.disc(LaunchText.PLATE, 6));
        this.reading = subject.number();
        this.icon = subject.icon();
        this.scale = new LaunchScale(subject);
        boolean level = subject.kind() == Subject.Kind.BATTERY || subject.kind() == Subject.Kind.SIGNAL;
        this.segments = new NumberProperty(key(ID, "segments"), "Ring segments",
                level ? (double) scale.divisions() : 1.0, 1, 20, 1, Section.DETAILS);
        this.showIcon = new FlagProperty(key(ID, "icon"), "Show icon",
                reading.unit().defaultValue().isEmpty(), Section.CONTENT);
        this.factor = level ? SMALL : 1;
        // Climbing fills the ring upwards from the left, like on a climb indicator.
        this.middle = scale.signed() ? 270 : 0;
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(reading.properties());
        all.addAll(text.properties());
        all.addAll(scale.properties());
        all.addAll(List.of(showIcon, RING_WIDTH, SWEEP, segments, INNER_RING));
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return text.applies(property, input, reading, input.get(showIcon));
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(2 * RADIUS * factor, 2 * RADIUS * factor);
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        g.scale(factor, factor);
        g.translate(RADIUS, RADIUS);
        double ringWidth = input.get(RING_WIDTH);
        scale.paintRing(g, input, RADIUS - ringWidth / 2, ringWidth, middle, input.get(SWEEP),
                input.get(segments).intValue());
        double inside = RADIUS - ringWidth - INNER_GAP;
        if (input.get(INNER_RING)) {
            Drawing.line(g, new Ellipse2D.Double(-inside, -inside, 2 * inside, 2 * inside),
                    input.color(Drawing.TRACK), 2);
        }

        Lettering number = LaunchText.fit(text.valueFont(input), 2 * inside - 22, reading.text(input),
                scale.widest(input));
        double half = number.capitalHeight() / 2;
        number.drawCentered(g, reading.text(input), 0, VALUE_Y, text.textColor(input));
        text.paintLabel(g, input, reading, 0, VALUE_Y - half - 14, LaunchText.CENTER, 1.4 * inside);
        text.unitFont(input, reading.unit(input), 0.4).drawCentered(g, reading.unit(input), 0, VALUE_Y + half + 20,
                text.labelColor(input));
        if (input.get(showIcon)) {
            // In the opening of the ring, or below the number when there is no unit.
            boolean alone = reading.unit(input).isEmpty();
            double size = alone ? ICON_SIZE : ICON_SIZE * 0.7;
            double y = alone ? VALUE_Y + half + 28 : inside - 16;
            icon.draw(g, -size / 2, y - size / 2, size, text.labelColor(input));
        }
    }
}
