package com.nikipo.ardupilotoverlay.overlay.style.glass;

import com.nikipo.ardupilotoverlay.overlay.style.Compass;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.NumberReading;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Line2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

/** A long capsule with compass letters that slide past the heading in the middle and fade at both ends. */
final class GlassStripStyle extends GlassStyle {

    private static final String ID = "glassStrip";
    private static final NumberProperty WIDTH =
            new NumberProperty(key(ID, "width"), "Width", 640.0, 300, 1600, 20, Section.LAYOUT);
    private static final NumberProperty HEIGHT =
            new NumberProperty(key(ID, "height"), "Height", 56.0, 40, 160, 2, Section.LAYOUT);
    private static final NumberProperty RANGE =
            new NumberProperty(key(ID, "range"), "Visible range (°)", 180.0, 40, 360, 10, Section.SCALE);
    private static final NumberProperty STEP =
            new NumberProperty(key(ID, "step"), "Mark every (°)", 15.0, 5, 45, 5, Section.SCALE);
    private static final FlagProperty NUMBERS =
            new FlagProperty(key(ID, "numbers"), "Numbers between the letters", false, Section.SCALE);
    private static final FlagProperty VALUE =
            new FlagProperty(key(ID, "value"), "Show heading in numbers", true, Section.CONTENT);
    private static final NumberProperty TEXT_SIZE =
            new NumberProperty(key(ID, "textSize"), "Text size", 28.0, 14, 80, 1, Section.TEXT);
    private static final ColorProperty NORTH =
            new ColorProperty(key(ID, "north"), "North", ICE, Section.COLORS);
    private static final ColorProperty BOX =
            new ColorProperty(key(ID, "box"), "Middle", "#ffffff30", Section.COLORS);

    private final NumberReading reading;

    GlassStripStyle(Subject subject) {
        super(ID, "Compass strip", GlassSurface.box(36, 7));
        this.reading = subject.number();
    }

    @Override
    List<StyleProperty<?>> ownProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(reading.properties());
        all.remove(reading.label());
        all.addAll(List.of(VALUE, WIDTH, HEIGHT, Drawing.TEXT, LABEL_COLOR, NORTH, BOX, TEXT_SIZE, RANGE, STEP,
                NUMBERS));
        return all;
    }

    @Override
    boolean ownApplies(StyleProperty<?> property, StyleInput input) {
        return property != BOX && property != reading.unit() && property != reading.decimals() || input.get(VALUE);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(input.get(WIDTH), input.get(HEIGHT));
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        double height = input.get(HEIGHT);
        Lettering font = lettering(input, input.get(TEXT_SIZE));
        // As wide as the longest heading, so it never changes.
        double box = input.get(VALUE) ? font.width("000" + "." + "0".repeat(input.get(reading.decimals()).intValue())
                + input.get(reading.unit())) + 36 : 0;
        double heading = reading.value(input);
        double card = input.get(WIDTH) - box;
        Graphics2D strip = Drawing.unflipped(g, box, card);
        strip.translate(box + card / 2, height / 2);
        if (Double.isFinite(heading)) {
            paintCard(strip, input, font, heading, card / 2);
        }
        Drawing.pointer(strip, 0, -height / 2 + 13, 11, 180, input.color(NORTH));
        strip.dispose();
        if (input.get(VALUE)) {
            g.setColor(input.color(BOX));
            g.fill(new RoundRectangle2D.Double(0, 0, box, height, height, height));
            font.drawCentered(g, reading.text(input) + reading.unit(input), box / 2, height / 2,
                    input.color(Drawing.TEXT));
        }
    }

    private void paintCard(Graphics2D g, StyleInput input, Lettering font, double heading, double half) {
        double unitsPerDegree = 2 * half / input.get(RANGE);
        int step = Compass.step(input, STEP);
        int first = (int) Math.ceil((heading - input.get(RANGE) / 2) / step) * step;
        for (int degrees = first; degrees <= heading + input.get(RANGE) / 2; degrees += step) {
            double x = (degrees - heading) * unitsPerDegree;
            boolean letter = degrees % 45 == 0;
            boolean north = degrees % 360 == 0;
            String text = Compass.name(degrees);
            boolean written = letter || input.get(NUMBERS);
            Lettering size = letter ? font : Lettering.label(18);
            double reach = written ? size.width(text) / 2 : 2;
            double visible = visibility(Math.abs(x), half - reach - 6);
            if (visible == 0) {
                continue;
            }
            Color color = Drawing.faded(input.color(north ? NORTH : letter ? Drawing.TEXT : LABEL_COLOR), visible);
            if (written) {
                size.drawCentered(g, text, x, 5, color);
            } else {
                Drawing.line(g, new Line2D.Double(x, -5, x, 5), color, 3);
            }
        }
    }

    /** 1 in the open, falling to 0 at the box in the middle and slowly towards the ends. */
    private static double visibility(double distance, double outer) {
        return Math.max(0, Math.min(1, (outer - distance) / (outer * 0.4)));
    }
}
