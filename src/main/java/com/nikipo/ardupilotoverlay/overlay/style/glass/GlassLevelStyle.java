package com.nikipo.ardupilotoverlay.overlay.style.glass;

import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.Limits;
import com.nikipo.ardupilotoverlay.overlay.style.NumberReading;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

/** A wide pane with label and value in one row, above a row of fine strokes that light up to the value. */
final class GlassLevelStyle extends GlassStyle {

    private static final String ID = "glassLevel";
    private static final NumberProperty WIDTH =
            new NumberProperty(key(ID, "width"), "Width", 320.0, 200, 1200, 20, Section.LAYOUT);
    private static final NumberProperty HEIGHT =
            new NumberProperty(key(ID, "barHeight"), "Bar height", 30.0, 6, 120, 2, Section.LAYOUT);
    private static final NumberProperty STROKES =
            new NumberProperty(key(ID, "strokes"), "Number of strokes", 36.0, 5, 100, 1, Section.DETAILS);
    private static final NumberProperty THICKNESS =
            new NumberProperty(key(ID, "thickness"), "Stroke width (%)", 50.0, 20, 100, 5, Section.DETAILS);
    private static final FlagProperty FADE =
            new FlagProperty(key(ID, "fade"), "Fade towards the start", true, Section.DETAILS);
    private static final FlagProperty NUMBERS =
            new FlagProperty(key(ID, "numbers"), "Scale numbers", true, Section.SCALE);
    private static final NumberProperty VALUE_SIZE =
            new NumberProperty(key(ID, "valueSize"), "Value size", 42.0, 16, 120, 2, Section.TEXT);

    private static final double GAP = 18;
    private static final double NUMBER_ROW = 24;
    private static final double NUMBER_SIZE = 17;

    private final NumberReading reading;
    private final Limits limits;

    GlassLevelStyle(Subject subject) {
        super(ID, "Level strokes", GlassSurface.box(26, 22));
        this.reading = subject.number();
        this.limits = new Limits(subject);
    }

    @Override
    List<StyleProperty<?>> ownProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(reading.properties());
        all.addAll(limits.properties());
        all.addAll(List.of(WIDTH, HEIGHT, Drawing.TEXT, LABEL_COLOR, ACCENT, TRACK, VALUE_SIZE, STROKES,
                THICKNESS, FADE, NUMBERS));
        return all;
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(input.get(WIDTH), barTop(input) + input.get(HEIGHT) + (input.get(NUMBERS) ? NUMBER_ROW : 0));
    }

    private double barTop(StyleInput input) {
        return lettering(input, input.get(VALUE_SIZE)).capitalHeight() + GAP;
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        double width = input.get(WIDTH);
        double baseline = barTop(input) - GAP;
        GlassValue value = GlassValue.fitting(reading, input, lettering(input, input.get(VALUE_SIZE)), width * 0.6);
        value.draw(g, width - value.width(), baseline, input.color(Drawing.TEXT));
        String label = input.get(reading.label());
        label(label, 20, width - value.width() - GAP).draw(g, label, 0, baseline, input.color(LABEL_COLOR));

        paintStrokes(g, input);
        if (input.get(NUMBERS)) {
            double bottom = contentSize(input).height();
            Lettering font = Lettering.label(NUMBER_SIZE);
            String max = limits.numberAt(input, 1);
            font.draw(g, limits.numberAt(input, 0), 0, bottom, input.color(LABEL_COLOR));
            font.draw(g, max, width - font.width(max), bottom, input.color(LABEL_COLOR));
        }
    }

    private void paintStrokes(Graphics2D g, StyleInput input) {
        int count = input.get(STROKES).intValue();
        double pitch = input.get(WIDTH) / (count - 1 + input.get(THICKNESS) / 100);
        double stroke = pitch * input.get(THICKNESS) / 100;
        double top = barTop(input);
        double height = input.get(HEIGHT);
        double lit = limits.fraction(input, reading.value(input)) * count;
        Color accent = input.color(ACCENT);
        Color track = input.color(TRACK);
        for (int i = 0; i < count; i++) {
            Color full = input.get(FADE) ? Drawing.faded(accent, 0.45 + 0.55 * Math.min(1, (i + 1) / Math.max(1, lit)))
                    : accent;
            // The last stroke lights up gradually, so the bar moves smoothly.
            g.setColor(Drawing.mix(track, full, lit - i));
            g.fill(new RoundRectangle2D.Double(i * pitch, top, stroke, height, stroke, stroke));
        }
    }
}
