package com.nikipo.ardupilotoverlay.overlay.style.glass;

import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.Limits;
import com.nikipo.ardupilotoverlay.overlay.style.NumberReading;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

/** A small pane with rising signal bars beside label and value. */
final class GlassSignalStyle extends GlassStyle {

    private static final String ID = "glassSignal";
    private static final NumberProperty BARS =
            new NumberProperty(key(ID, "bars"), "Number of bars", 5.0, 3, 12, 1, Section.DETAILS);
    private static final NumberProperty BAR_WIDTH =
            new NumberProperty(key(ID, "barWidth"), "Bar width", 10.0, 4, 30, 1, Section.DETAILS);
    private static final NumberProperty BAR_GAP =
            new NumberProperty(key(ID, "barGap"), "Gap between bars", 6.0, 2, 30, 1, Section.DETAILS);
    private static final NumberProperty HEIGHT =
            new NumberProperty(key(ID, "height"), "Bar height", 56.0, 30, 160, 2, Section.LAYOUT);
    private static final NumberProperty VALUE_SIZE =
            new NumberProperty(key(ID, "valueSize"), "Value size", 40.0, 16, 120, 2, Section.TEXT);

    private static final double GAP = 20;
    private static final double ROW_GAP = 11;
    private static final double LOWEST = 0.3;

    private final NumberReading reading;
    private final Limits limits;

    GlassSignalStyle(Subject subject) {
        super(ID, "Signal bars", GlassSurface.box(24, 20));
        this.reading = subject.number();
        this.limits = new Limits(subject);
    }

    @Override
    List<StyleProperty<?>> ownProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(reading.properties());
        all.addAll(limits.properties());
        all.addAll(List.of(HEIGHT, Drawing.TEXT, LABEL_COLOR, TRACK, VALUE_SIZE, BARS, BAR_WIDTH, BAR_GAP));
        all.addAll(LEVELS.properties());
        return all;
    }

    @Override
    protected Size contentSize(StyleInput input) {
        double text = Math.max(value(input).width(), Lettering.label(18).width(input.get(reading.label())));
        return new Size(barsWidth(input) + GAP + text, Math.max(input.get(HEIGHT), textHeight(input)));
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        double height = contentSize(input).height();
        paintBars(g, input, (height + input.get(HEIGHT)) / 2);

        double left = barsWidth(input) + GAP;
        double bottom = (height + textHeight(input)) / 2;
        value(input).draw(g, left, bottom, input.color(Drawing.TEXT));
        Lettering.label(18).draw(g, input.get(reading.label()), left,
                bottom - value(input).height() - ROW_GAP, input.color(LABEL_COLOR));
    }

    private void paintBars(Graphics2D g, StyleInput input, double bottom) {
        int count = input.get(BARS).intValue();
        double width = input.get(BAR_WIDTH);
        double fraction = limits.fraction(input, reading.value(input));
        // Any signal at all lights the first bar.
        long lit = (long) Math.ceil(fraction * count);
        Color color = LEVELS.of(input, fraction);
        for (int i = 0; i < count; i++) {
            double height = input.get(HEIGHT) * (LOWEST + (1 - LOWEST) * i / (count - 1));
            g.setColor(i < lit ? color : input.color(TRACK));
            g.fill(new RoundRectangle2D.Double(i * (width + input.get(BAR_GAP)), bottom - height, width, height,
                    width * 0.8, width * 0.8));
        }
    }

    private GlassValue value(StyleInput input) {
        return GlassValue.of(reading, input, lettering(input, input.get(VALUE_SIZE)));
    }

    private double textHeight(StyleInput input) {
        return value(input).height() + ROW_GAP + Lettering.label(18).capitalHeight();
    }

    private static double barsWidth(StyleInput input) {
        double pitch = input.get(BAR_WIDTH) + input.get(BAR_GAP);
        return input.get(BARS) * pitch - input.get(BAR_GAP);
    }
}
