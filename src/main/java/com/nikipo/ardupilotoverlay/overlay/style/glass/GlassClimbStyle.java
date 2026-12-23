package com.nikipo.ardupilotoverlay.overlay.style.glass;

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
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

/** A pane with a slider that rests in the middle, and rises when climbing and drops when sinking. */
final class GlassClimbStyle extends GlassStyle {

    private static final String ID = "glassClimb";
    private static final ColorProperty UP = new ColorProperty(key(ID, "up"), "Climbing", ICE, Section.COLORS);
    private static final ColorProperty DOWN =
            new ColorProperty(key(ID, "down"), "Sinking", "#ffc65cff", Section.COLORS);
    private static final NumberProperty HEIGHT =
            new NumberProperty(key(ID, "height"), "Height", 160.0, 110, 500, 10, Section.LAYOUT);
    private static final NumberProperty THICKNESS =
            new NumberProperty(key(ID, "thickness"), "Bar width", 12.0, 4, 40, 1, Section.DETAILS);
    private static final NumberProperty KNOB =
            new NumberProperty(key(ID, "knob"), "Dot size", 22.0, 0, 60, 2, Section.DETAILS);
    private static final FlagProperty NUMBERS =
            new FlagProperty(key(ID, "numbers"), "Scale numbers", true, Section.SCALE);
    private static final NumberProperty VALUE_SIZE =
            new NumberProperty(key(ID, "valueSize"), "Value size", 42.0, 16, 100, 2, Section.TEXT);

    private static final double TEXT_WIDTH = 158;
    private static final double ROW_GAP = 13;
    private static final double SCALE_WIDTH = 38;

    private final NumberProperty range;
    private final NumberReading reading;

    GlassClimbStyle(Subject subject) {
        super(ID, "Climb slider", GlassSurface.box(28, 22));
        this.reading = subject.number();
        this.range = new NumberProperty(key(ID, "range"), "Range (±)", subject.max(), 1, 1000, 1, Section.SCALE,
                subject.number().usualUnit());
    }

    @Override
    List<StyleProperty<?>> ownProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(reading.properties());
        all.addAll(List.of(range, HEIGHT, UP, DOWN, Drawing.TEXT, LABEL_COLOR, TRACK, VALUE_SIZE, THICKNESS, KNOB,
                NUMBERS));
        return all;
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(TEXT_WIDTH + (input.get(NUMBERS) ? SCALE_WIDTH : 14) + sliderWidth(input), input.get(HEIGHT));
    }

    private static double sliderWidth(StyleInput input) {
        return Math.max(input.get(THICKNESS), input.get(KNOB));
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        g.translate(0, input.get(HEIGHT) / 2);
        paintText(g, input);
        paintSlider(g, input, contentSize(input).width() - sliderWidth(input) / 2);
    }

    private void paintText(Graphics2D g, StyleInput input) {
        GlassValue value = GlassValue.fitting(reading, input, lettering(input, input.get(VALUE_SIZE)), TEXT_WIDTH);
        String label = input.get(reading.label());
        Lettering labelFont = label(label, 19, TEXT_WIDTH);
        double top = -(labelFont.capitalHeight() + ROW_GAP + value.height()) / 2;
        labelFont.draw(g, label, 0, top + labelFont.capitalHeight(), input.color(LABEL_COLOR));
        value.draw(g, 0, -top, input.color(Drawing.TEXT));
    }

    private void paintSlider(Graphics2D g, StyleInput input, double x) {
        double half = input.get(HEIGHT) / 2;
        double thickness = input.get(THICKNESS);
        double knob = input.get(KNOB);
        // The dot stays inside the bar at both ends.
        double travel = half - knob / 2;
        g.setColor(input.color(TRACK));
        g.fill(new RoundRectangle2D.Double(x - thickness / 2, -half, thickness, 2 * half, thickness, thickness));
        if (input.get(NUMBERS)) {
            paintNumbers(g, input, x - sliderWidth(input) / 2 - 10, travel);
        }

        double value = reading.value(input);
        if (!Double.isFinite(value)) {
            return;
        }
        double y = -Math.signum(value) * travel * Drawing.fraction(Math.abs(value), 0, input.get(range));
        Color color = input.color(value < 0 ? DOWN : UP);
        g.setColor(color);
        g.fill(new RoundRectangle2D.Double(x - thickness / 2, Math.min(0, y), thickness, Math.abs(y),
                thickness / 2, thickness / 2));
        g.setColor(input.color(Drawing.TEXT));
        g.fill(new Ellipse2D.Double(x - knob / 2, y - knob / 2, knob, knob));
    }

    private void paintNumbers(Graphics2D g, StyleInput input, double right, double travel) {
        Lettering font = Lettering.label(17);
        double limit = input.get(range);
        for (int side : new int[]{1, 0, -1}) {
            String text = NumberReading.format(side * limit, 0);
            Lettering fitted = font.fitting(text, SCALE_WIDTH - 6);
            fitted.draw(g, text, right - fitted.width(text), -side * travel + fitted.capitalHeight() / 2,
                    input.color(LABEL_COLOR));
        }
    }
}
