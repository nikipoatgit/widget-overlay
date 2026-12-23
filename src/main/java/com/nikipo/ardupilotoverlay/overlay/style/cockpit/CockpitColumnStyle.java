package com.nikipo.ardupilotoverlay.overlay.style.cockpit;

import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.Limits;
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

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/** An engine gauge: a column that fills up beside a scale with coloured ranges, and the value below it. */
final class CockpitColumnStyle extends CockpitStyle {

    private static final String ID = "cockpitColumn";
    private static final NumberProperty HEIGHT =
            new NumberProperty(key(ID, "height"), "Column height", 130.0, 60, 600, 10, Section.LAYOUT);
    private static final NumberProperty THICKNESS =
            new NumberProperty(key(ID, "thickness"), "Column width", 24.0, 6, 50, 2, Section.LAYOUT);
    private static final NumberProperty VALUE_SIZE =
            new NumberProperty(key(ID, "valueSize"), "Value size", 34.0, 16, 48, 2, Section.TEXT);
    private static final NumberProperty DIVISIONS =
            new NumberProperty(key(ID, "divisions"), "Scale divisions", 4.0, 1, 10, 1, Section.SCALE);
    private static final FlagProperty NUMBERS =
            new FlagProperty(key(ID, "numbers"), "Scale numbers", true, Section.DETAILS);
    private static final FlagProperty RANGES =
            new FlagProperty(key(ID, "ranges"), "Coloured ranges", true, Section.DETAILS);
    private static final ColorProperty TRACK = Drawing.track("#ffffff40");

    private static final double WIDTH = 132;
    private static final double HEADER = 34;
    private static final double FOOTER = 46;

    private final Limits limits;
    private final CockpitBands bands;

    CockpitColumnStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Engine column", PanelLook.box(GLASS, 8, 14), subject);
        this.limits = new Limits(subject);
        this.bands = new CockpitBands(subject);
    }

    @Override
    List<StyleProperty<?>> instrumentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(limits.properties());
        all.addAll(bands.properties());
        all.addAll(List.of(HEIGHT, THICKNESS, VALUE_SIZE, TRACK, DIVISIONS, NUMBERS));
        if (bands.several()) {
            all.add(RANGES);
        }
        return all;
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(WIDTH, HEADER + input.get(HEIGHT) + FOOTER);
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        double height = input.get(HEIGHT);
        double thickness = input.get(THICKNESS);
        Color small = input.color(LABEL_COLOR);
        String label = label(input);
        Lettering labelFont = labelLettering(label, 19, WIDTH);
        labelFont.drawCentered(g, label, WIDTH / 2, 8, small);

        double x = WIDTH / 2 + 4;
        g.setColor(input.color(TRACK));
        g.fill(new Rectangle2D.Double(x, HEADER, thickness, height));
        double fraction = limits.fraction(input, reading.value(input));
        g.setColor(bands.color(input, fraction));
        g.fill(new Rectangle2D.Double(x, HEADER + height * (1 - fraction), thickness, height * fraction));
        if (Double.isFinite(reading.value(input))) {
            Drawing.pointer(g, x + thickness + 3, HEADER + height * (1 - fraction), 14, -90, input.color(TEXT));
        }
        paintScale(g, input, x - 5, height);
        paintValue(g, input, HEADER + height + FOOTER);
    }

    private void paintScale(Graphics2D g, StyleInput input, double x, double height) {
        if (bands.several() && input.get(RANGES)) {
            bands.forEach(input, (from, to, color) -> {
                g.setColor(color);
                g.fill(new Rectangle2D.Double(x - 4, HEADER + height * (1 - to), 4, height * (to - from)));
            });
        }
        int divisions = input.get(DIVISIONS).intValue();
        Lettering font = lettering(input, 17);
        for (int i = 0; i <= divisions; i++) {
            double y = HEADER + height * (1 - (double) i / divisions);
            Drawing.line(g, new Line2D.Double(x - 11, y, x - 1, y), input.color(LABEL_COLOR), 2);
            if (input.get(NUMBERS)) {
                double value = limits.valueAt(input, (double) i / divisions);
                drawRight(g, font, NumberReading.format(value, value == Math.rint(value) ? 0 : 1), x - 18,
                        y + font.capitalHeight() / 2, input.color(LABEL_COLOR));
            }
        }
    }

    /** Value and unit side by side, centred together. */
    private void paintValue(Graphics2D g, StyleInput input, double baseline) {
        String unit = reading.unit(input);
        Lettering unitFont = labelLettering(unit, 21, WIDTH / 3);
        double unitRoom = unit.isEmpty() ? 0 : unitFont.width(unit) + 5;
        Lettering font = valueLettering(input, input.get(VALUE_SIZE), WIDTH - unitRoom);
        String text = reading.text(input);
        double x = (WIDTH - font.width(text) - unitRoom) / 2;
        font.drawWithUnit(g, text, x, baseline, input.color(TEXT), unitFont, unit, 5, input.color(LABEL_COLOR));
    }
}
