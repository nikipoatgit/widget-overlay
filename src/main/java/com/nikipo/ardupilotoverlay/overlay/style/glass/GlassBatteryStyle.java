package com.nikipo.ardupilotoverlay.overlay.style.glass;

import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.Limits;
import com.nikipo.ardupilotoverlay.overlay.style.NumberReading;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

/** A capsule that is the battery itself: it is filled from the left as far as the battery is charged. */
final class GlassBatteryStyle extends GlassStyle {

    private static final String ID = "glassBattery";
    private static final NumberProperty WIDTH =
            new NumberProperty(key(ID, "width"), "Width", 290.0, 160, 800, 10, Section.LAYOUT);
    private static final NumberProperty HEIGHT =
            new NumberProperty(key(ID, "height"), "Height", 64.0, 36, 200, 2, Section.LAYOUT);
    private static final NumberProperty STRENGTH =
            new NumberProperty(key(ID, "strength"), "Fill strength (%)", 55.0, 10, 100, 5, Section.DETAILS);
    /** Dark, so white text stays readable on the filled part too. */
    private static final ColorProperty EMPTY =
            new ColorProperty(key(ID, "empty"), "Empty part", "#0a0e1473", Section.COLORS);
    private static final NumberProperty VALUE_SIZE =
            new NumberProperty(key(ID, "valueSize"), "Value size", 38.0, 16, 120, 2, Section.TEXT);

    private static final float SOFT_END = 22;

    private final NumberReading reading;
    private final Limits limits;

    GlassBatteryStyle(Subject subject) {
        super(ID, "Filled capsule", GlassSurface.box(40, 8));
        this.reading = subject.number();
        this.limits = new Limits(subject);
    }

    @Override
    List<StyleProperty<?>> ownProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(reading.properties());
        all.addAll(limits.properties());
        all.addAll(List.of(SHOW_LABEL, WIDTH, HEIGHT, Drawing.TEXT, LABEL_COLOR, VALUE_SIZE, EMPTY, STRENGTH));
        all.addAll(LEVELS.properties());
        return all;
    }

    @Override
    boolean ownApplies(StyleProperty<?> property, StyleInput input) {
        return property != reading.label() && property != LABEL_COLOR || input.get(SHOW_LABEL);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(input.get(WIDTH), input.get(HEIGHT));
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        double width = input.get(WIDTH);
        double height = input.get(HEIGHT);
        paintLevel(g, input, width, height);

        double inset = 24;
        double room = width - 2 * inset;
        GlassValue value = GlassValue.fitting(reading, input, lettering(input, Math.min(input.get(VALUE_SIZE), height)),
                room * 0.6);
        value.draw(g, inset, (height + value.height()) / 2, input.color(Drawing.TEXT));
        if (input.get(SHOW_LABEL)) {
            String label = input.get(reading.label());
            Lettering font = label(label, 18, room - value.width() - 16);
            font.draw(g, label, width - inset - font.width(label), (height + font.capitalHeight()) / 2,
                    input.color(LABEL_COLOR));
        }
    }

    private void paintLevel(Graphics2D g, StyleInput input, double width, double height) {
        RoundRectangle2D capsule = new RoundRectangle2D.Double(0, 0, width, height, height, height);
        g.setColor(input.color(EMPTY));
        g.fill(capsule);
        double fraction = limits.fraction(input, reading.value(input));
        if (fraction > 0) {
            // The end is soft, because a hard edge behind the text looks like a mistake.
            Color color = Drawing.faded(LEVELS.of(input, fraction), input.get(STRENGTH) / 100);
            float end = (float) (width * fraction);
            float soft = fraction < 1 ? SOFT_END : 0.1f;
            g.setPaint(new GradientPaint(end - soft, 0, color, end + (fraction < 1 ? soft : 0), 0,
                    Drawing.faded(color, 0)));
            g.fill(capsule);
        }
    }
}
