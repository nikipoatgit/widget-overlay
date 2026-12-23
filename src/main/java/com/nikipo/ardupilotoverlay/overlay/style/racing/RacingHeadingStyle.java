package com.nikipo.ardupilotoverlay.overlay.style.racing;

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
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/** A slanted strip of compass directions that slides behind a coloured tag with the heading. */
final class RacingHeadingStyle extends RacingStyle {

    private static final String ID = "racingHeading";
    private static final ColorProperty TAG_TEXT =
            new ColorProperty(key(ID, "tagText"), "Text on the tag", "#14161bff", Section.COLORS);
    private static final NumberProperty WIDTH =
            new NumberProperty(key(ID, "width"), "Width", 700.0, 240, 1800, 20, Section.LAYOUT);
    private static final NumberProperty VISIBLE =
            new NumberProperty(key(ID, "visible"), "Visible directions (°)", 180.0, 40, 360, 10, Section.SCALE);
    private static final NumberProperty LABEL_STEP =
            new NumberProperty(key(ID, "labelStep"), "Direction every (°)", 30.0, 15, 90, 15, Section.SCALE);
    private static final FlagProperty TICKS = new FlagProperty(key(ID, "ticks"), "Show marks", true, Section.DETAILS);
    private static final NumberProperty TEXT_SIZE =
            new NumberProperty(key(ID, "textSize"), "Direction size", 27.0, 14, 40, 1, Section.TEXT);

    private static final double HEIGHT = 60;
    private static final double TAG_WIDTH = 124;
    private static final int TICK_STEP = 5;

    private final NumberReading reading;

    RacingHeadingStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Direction strip", PanelLook.box(PLATE, 6, 0));
        this.reading = subject.number();
    }

    @Override
    protected List<StyleProperty<?>> styleProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(reading.properties());
        all.remove(reading.label());
        all.addAll(List.of(WIDTH, ACCENT, TAG_TEXT, Drawing.TEXT, LABEL_COLOR, VISIBLE, LABEL_STEP, TICKS, TEXT_SIZE));
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return property != LABEL_COLOR || input.get(TICKS);
    }

    @Override
    Size uprightSize(StyleInput input) {
        return new Size(input.get(WIDTH), HEIGHT);
    }

    @Override
    void paintUpright(Graphics2D g, StyleInput input) {
        double middle = (input.get(WIDTH) + TAG_WIDTH) / 2;
        double heading = reading.value(input);
        if (Double.isFinite(heading)) {
            Graphics2D strip = Drawing.unflipped(g, TAG_WIDTH, input.get(WIDTH) - TAG_WIDTH);
            paintStrip(strip, input, middle, heading);
            strip.dispose();
        }
        Drawing.pointer(g, middle, 12, 12, 180, input.color(ACCENT));
        g.setColor(input.color(ACCENT));
        g.fill(new Rectangle2D.Double(0, 0, TAG_WIDTH, HEIGHT));
        RacingNumber number = RacingNumber.of(reading, null, input, 46).fitted(TAG_WIDTH - 14);
        number.draw(g, (TAG_WIDTH - number.width()) / 2, (HEIGHT + number.height()) / 2, input.color(TAG_TEXT));
    }

    private static void paintStrip(Graphics2D g, StyleInput input, double middle, double heading) {
        double unitsPerDegree = (input.get(WIDTH) - TAG_WIDTH) / input.get(VISIBLE);
        Lettering font = Lettering.of(input.get(FONT), input.get(TEXT_SIZE));
        int labelStep = Compass.step(input, LABEL_STEP);
        int first = Math.ceilDiv((int) Math.floor(heading - input.get(VISIBLE) / 2), TICK_STEP) * TICK_STEP;
        for (int angle = first; angle <= heading + input.get(VISIBLE) / 2; angle += TICK_STEP) {
            double x = middle + (angle - heading) * unitsPerDegree;
            boolean labelled = Math.floorMod(angle, labelStep) == 0;
            if (input.get(TICKS)) {
                g.setColor(Drawing.faded(input.color(LABEL_COLOR), visibility(input, x, 2)));
                double length = labelled ? 13 : 7;
                g.fill(new Rectangle2D.Double(x - 1.25, HEIGHT - length, 2.5, length));
            }
            if (labelled) {
                String text = Compass.name(angle);
                font.drawCentered(g, text, x, input.get(TICKS) ? HEIGHT / 2 - 5 : HEIGHT / 2,
                        Drawing.faded(input.color(Drawing.TEXT), visibility(input, x, font.width(text) / 2)));
            }
        }
    }

    /** From 1 to 0 as a part of the strip reaches one of its ends or the tag. */
    private static double visibility(StyleInput input, double x, double halfWidth) {
        double toEnd = Math.min(x - TAG_WIDTH, input.get(WIDTH) - x);
        return Math.max(0, Math.min(1, (toEnd - 8 - halfWidth) / 40));
    }
}
