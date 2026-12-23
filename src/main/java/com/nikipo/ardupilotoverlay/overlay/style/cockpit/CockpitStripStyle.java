package com.nikipo.ardupilotoverlay.overlay.style.cockpit;

import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.Limits;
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

/** A flat engine strip: label and value above a horizontal scale with a triangle that slides along it. */
final class CockpitStripStyle extends CockpitStyle {

    private static final String ID = "cockpitStrip";
    private static final NumberProperty WIDTH =
            new NumberProperty(key(ID, "width"), "Width", 260.0, 160, 1000, 10, Section.LAYOUT);
    private static final NumberProperty THICKNESS =
            new NumberProperty(key(ID, "thickness"), "Scale thickness", 8.0, 2, 24, 1, Section.DETAILS);
    private static final NumberProperty VALUE_SIZE =
            new NumberProperty(key(ID, "valueSize"), "Value size", 32.0, 16, 40, 2, Section.TEXT);
    private static final NumberProperty POINTER_SIZE =
            new NumberProperty(key(ID, "pointerSize"), "Pointer size", 17.0, 8, 30, 1, Section.DETAILS);
    private static final ColorProperty POINTER =
            new ColorProperty(key(ID, "pointer"), "Pointer", "#ffffffff", Section.COLORS);
    private static final NumberProperty DIVISIONS =
            new NumberProperty(key(ID, "divisions"), "Scale divisions", 4.0, 1, 20, 1, Section.SCALE);
    private static final FlagProperty MARKS =
            new FlagProperty(key(ID, "marks"), "Scale marks", true, Section.DETAILS);

    private static final ColorProperty TRACK = Drawing.track("#ffffff59");

    private static final double BASELINE = 25;
    private static final double SCALE_Y = 51;
    private static final double HEIGHT = 65;

    private final Limits limits;
    private final CockpitBands bands;

    CockpitStripStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Engine strip", PanelLook.box(GLASS, 8, 12), subject);
        this.limits = new Limits(subject);
        this.bands = new CockpitBands(subject);
    }

    @Override
    List<StyleProperty<?>> instrumentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(limits.properties());
        all.addAll(bands.properties());
        all.addAll(List.of(WIDTH, VALUE_SIZE, POINTER, POINTER_SIZE, THICKNESS, DIVISIONS, MARKS));
        if (!bands.several()) {
            all.add(TRACK);
        }
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return property != DIVISIONS ? super.contentApplies(property, input) : input.get(MARKS);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(input.get(WIDTH), HEIGHT);
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        double width = input.get(WIDTH);
        String unit = reading.unit(input);
        Lettering unitFont = labelLettering(unit, 21, width / 5);
        Lettering font = valueLettering(input, input.get(VALUE_SIZE), width / 2);
        String text = reading.text(input);
        double valueRight = unit.isEmpty() ? width : width - unitFont.width(unit) - 6;
        font.drawWithUnit(g, text, valueRight - font.width(text), BASELINE, input.color(TEXT),
                unitFont, unit, 6, input.color(LABEL_COLOR));
        String label = label(input);
        double labelRoom = valueRight - Math.max(font.width(text), font.width("88.8")) - 12;
        labelLettering(label, 20, labelRoom).draw(g, label, 0, BASELINE, input.color(LABEL_COLOR));
        paintScale(g, input, width);
    }

    private void paintScale(Graphics2D g, StyleInput input, double width) {
        double half = input.get(THICKNESS) / 2;
        double value = reading.value(input);
        double fraction = limits.fraction(input, value);
        if (bands.several()) {
            // Gaps between the ranges keep them apart without colour, too.
            bands.forEach(input, (from, to, color) -> {
                double start = from * width + (from > 0 ? 2 : 0);
                paintPart(g, start, to * width, half, Drawing.faded(color, Double.isFinite(value) ? 1 : 0.4));
            });
        } else {
            paintPart(g, 0, width, half, input.color(TRACK));
            paintPart(g, 0, fraction * width, half, bands.color(input, fraction));
        }
        if (input.get(MARKS)) {
            int divisions = input.get(DIVISIONS).intValue();
            for (int i = 0; i <= divisions; i++) {
                double x = 1 + (width - 2) * i / divisions;
                Drawing.line(g, new Line2D.Double(x, SCALE_Y + half + 3, x, HEIGHT - 1), input.color(LABEL_COLOR), 2);
            }
        }
        if (Double.isFinite(value)) {
            Drawing.pointer(g, fraction * width, SCALE_Y + half - 1, input.get(POINTER_SIZE), 180,
                    input.color(POINTER));
        }
    }

    private static void paintPart(Graphics2D g, double from, double to, double half, Color color) {
        g.setColor(color);
        g.fill(new Rectangle2D.Double(from, SCALE_Y - half, to - from, 2 * half));
    }
}
