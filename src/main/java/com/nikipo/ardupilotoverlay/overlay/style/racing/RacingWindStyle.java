package com.nikipo.ardupilotoverlay.overlay.style.racing;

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
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

/** A ring with north at the top. A coloured wedge comes in from where the wind blows. */
final class RacingWindStyle extends BaseStyle {

    private static final String ID = "racingWind";
    private static final NumberProperty SEGMENTS =
            new NumberProperty(key(ID, "segments"), "Segments", 48.0, 16, 96, 4, Section.DETAILS);
    private static final NumberProperty THICKNESS =
            new NumberProperty(key(ID, "thickness"), "Ring width", 10.0, 4, 20, 1, Section.DETAILS);
    private static final NumberProperty WEDGE =
            new NumberProperty(key(ID, "wedge"), "Wedge size", 24.0, 10, 36, 2, Section.DETAILS);
    private static final FlagProperty NORTH = new FlagProperty(key(ID, "north"), "Show north", true, Section.DETAILS);
    private static final NumberProperty VALUE_SIZE =
            new NumberProperty(key(ID, "valueSize"), "Value size", 52.0, 20, 70, 2, Section.TEXT);

    private static final double RADIUS = 104;
    /** Room between the outer edge and the wedge, which holds the ring and the letter. */
    private static final double EDGE = 21;
    /** How far the ring is coloured on each side of the wind, in degrees. */
    private static final double SPREAD = 12;

    private final NumberReading reading;

    RacingWindStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Wind ring", PanelLook.disc(RacingStyle.PLATE, 10));
        this.reading = subject.number();
    }

    @Override
    protected boolean canFlip() {
        return false;
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(reading.properties());
        all.addAll(List.of(RacingStyle.SHOW_LABEL, RacingStyle.ACCENT, RacingStyle.TRACK, Drawing.TEXT,
                RacingStyle.LABEL_COLOR, SEGMENTS, THICKNESS, WEDGE, NORTH, RacingStyle.FONT, VALUE_SIZE,
                RacingStyle.LABEL_SIZE, RacingSlant.ANGLE));
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return property != reading.label() && property != RacingStyle.LABEL_SIZE && property != RacingStyle.LABEL_COLOR
                || input.get(RacingStyle.SHOW_LABEL);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(2 * RADIUS, 2 * RADIUS);
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        g.translate(RADIUS, RADIUS);
        double direction = reading.value(input);
        paintRing(g, input, direction);
        if (Double.isFinite(direction)) {
            // Its tip points to the middle, as the wind does.
            double tip = RADIUS - EDGE - input.get(WEDGE);
            Drawing.pointer(g, RacingRing.x(direction, tip), RacingRing.y(direction, tip), input.get(WEDGE),
                    direction + 180, input.color(RacingStyle.ACCENT));
        }
        boolean labelled = input.get(RacingStyle.SHOW_LABEL);
        Graphics2D slanted = RacingSlant.slanted(g, input, 0, 0);
        RacingNumber number = RacingNumber.of(reading, null, input, input.get(VALUE_SIZE)).fitted(100);
        number.draw(slanted, -number.width() / 2 + 3, number.height() / 2 - (labelled ? 8 : 0),
                input.color(Drawing.TEXT));
        slanted.dispose();
        if (labelled) {
            String label = input.get(reading.label());
            RacingStyle.labelFont(input, label, 88).drawCentered(g, label, 0, 28, input.color(RacingStyle.LABEL_COLOR));
        }
    }

    private static void paintRing(Graphics2D g, StyleInput input, double direction) {
        int count = input.get(SEGMENTS).intValue();
        double step = 360.0 / count;
        for (int i = 0; i < count; i++) {
            double angle = i * step;
            // The letter stands in a gap of the ring.
            if (!input.get(NORTH) || Math.abs(Math.IEEEremainder(angle, 360)) > 11) {
                RacingRing.segment(g, angle - step * 0.32, angle + step * 0.32, RADIUS - input.get(THICKNESS), RADIUS,
                        input.color(Math.abs(Math.IEEEremainder(angle - direction, 360)) < SPREAD
                                ? RacingStyle.ACCENT : RacingStyle.TRACK));
            }
        }
        if (input.get(NORTH)) {
            Lettering.of(input.get(RacingStyle.FONT), 24).drawCentered(g, "N", 0, -RADIUS + 9,
                    input.color(Drawing.TEXT));
        }
    }
}
