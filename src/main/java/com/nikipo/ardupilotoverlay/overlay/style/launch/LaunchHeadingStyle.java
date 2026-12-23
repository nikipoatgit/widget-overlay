package com.nikipo.ardupilotoverlay.overlay.style.launch;

import com.nikipo.ardupilotoverlay.overlay.style.BaseStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Compass;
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
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.util.ArrayList;
import java.util.List;

/** A near-black compass disc: dots on a hairline ring, four letters, a white pointer and the angle in the middle. */
final class LaunchHeadingStyle extends BaseStyle {

    private static final String ID = "launchHeading";
    private static final String CARD = "Compass";
    private static final String POINTER = "Pointer";
    private static final ColorProperty ACCENT = Drawing.accent(LaunchText.WHITE);
    private static final FlagProperty LETTERS =
            new FlagProperty(key(ID, "letters"), "Compass letters", true, Section.SCALE);
    private static final NumberProperty LETTER_SIZE =
            new NumberProperty(key(ID, "letterSize"), "Letter size", 21.0, 12, 40, 1, Section.TEXT);
    private static final NumberProperty DOTS =
            new NumberProperty(key(ID, "dots"), "Dots on the ring", 12.0, 0, 72, 4, Section.SCALE);
    private static final NumberProperty DOT_SIZE =
            new NumberProperty(key(ID, "dotSize"), "Dot size", 7.0, 2, 20, 1, Section.DETAILS);
    private static final NumberProperty RING_WIDTH =
            new NumberProperty(key(ID, "ringWidth"), "Ring width", 2.0, 1, 12, 1, Section.DETAILS);
    private static final NumberProperty POINTER_SIZE =
            new NumberProperty(key(ID, "pointerSize"), "Pointer size", 16.0, 8, 40, 2, Section.DETAILS);

    private static final double RADIUS = 104;
    private static final double RING = 98;
    private static final double LETTER_RADIUS = 74;
    private static final double INSIDE = 60;

    private final NumberReading reading;
    private final boolean wind;
    private final LaunchText text = new LaunchText(ID, 42, 17);
    private final ChoiceProperty moves;

    LaunchHeadingStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Launch compass", PanelLook.disc(LaunchText.PLATE, 6));
        this.reading = subject.number();
        this.wind = subject.kind() == Subject.Kind.WIND_DIRECTION;
        this.moves = new ChoiceProperty(key(ID, "moves"), "Turning part", wind ? POINTER : CARD,
                List.of(CARD, POINTER), Section.CONTENT);
    }

    @Override
    protected boolean canFlip() {
        return false;
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(reading.properties());
        all.addAll(text.properties());
        all.addAll(List.of(ACCENT, Drawing.TRACK, moves, LETTERS, LETTER_SIZE, DOTS, DOT_SIZE, RING_WIDTH,
                POINTER_SIZE));
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return text.applies(property, input, reading, true) && (property != LETTER_SIZE || input.get(LETTERS))
                && (property != DOT_SIZE || input.get(DOTS) > 0);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(2 * RADIUS, 2 * RADIUS);
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        g.translate(RADIUS, RADIUS);
        double angle = reading.value(input);
        boolean known = Double.isFinite(angle);
        boolean cardTurns = input.get(moves).equals(CARD);
        paintCard(g, input, known && cardTurns ? -angle : 0, known);
        if (known) {
            paintPointer(g, input, cardTurns ? 0 : angle);
        }

        double half = text.valueFont(input).capitalHeight() / 2;
        double y = text.showsLabel(input) ? 9 : 0;
        // The number itself is centred; its degree sign hangs outside.
        String value = reading.text(input);
        Lettering font = LaunchText.fit(text.valueFont(input), 2 * INSIDE - 28, value, "000");
        font.drawCentered(g, value, 0, y, text.textColor(input));
        font.draw(g, reading.unit(input), font.width(value) / 2, y + font.capitalHeight() / 2, text.textColor(input));
        text.paintLabel(g, input, reading, 0, y - half - 11, LaunchText.CENTER, 1.75 * INSIDE);
    }

    private void paintCard(Graphics2D g, StyleInput input, double turn, boolean known) {
        Drawing.line(g, new Ellipse2D.Double(-RING, -RING, 2 * RING, 2 * RING), input.color(Drawing.TRACK),
                input.get(RING_WIDTH));
        Color grey = text.labelColor(input);
        int dots = input.get(DOTS).intValue();
        double size = input.get(DOT_SIZE);
        g.setColor(known ? grey : input.color(Drawing.TRACK));
        for (int i = 0; i < dots; i++) {
            double angle = Math.toRadians(turn + 360.0 * i / dots);
            g.fill(new Ellipse2D.Double(Math.sin(angle) * RING - size / 2, -Math.cos(angle) * RING - size / 2,
                    size, size));
        }
        if (input.get(LETTERS) && known) {
            Lettering font = text.valueFont(input).resized(
                    input.get(LETTER_SIZE) / text.valueFont(input).font().getSize2D());
            for (int direction = 0; direction < 360; direction += 90) {
                double angle = Math.toRadians(turn + direction);
                font.drawCentered(g, Compass.name(direction), Math.sin(angle) * LETTER_RADIUS,
                        -Math.cos(angle) * LETTER_RADIUS, direction == 0 ? input.color(ACCENT) : grey);
            }
        }
    }

    /** Points inwards at the card, or from where the wind comes; a turning heading pointer points outwards. */
    private void paintPointer(Graphics2D g, StyleInput input, double angle) {
        Graphics2D turned = (Graphics2D) g.create();
        turned.rotate(Math.toRadians(angle));
        double size = input.get(POINTER_SIZE);
        boolean inwards = wind || input.get(moves).equals(CARD);
        Drawing.pointer(turned, 0, inwards ? size - RADIUS : -RADIUS, size, inwards ? 180 : 0, input.color(ACCENT));
        turned.dispose();
    }
}
