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
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.util.ArrayList;
import java.util.List;

/** The compass unrolled into a thin line with dots that slides below the current heading. */
final class LaunchCourseStyle extends BaseStyle {

    private static final String ID = "launchCourse";
    private static final ColorProperty ACCENT = Drawing.accent(LaunchText.WHITE);
    private static final NumberProperty WIDTH =
            new NumberProperty(key(ID, "width"), "Width", 640.0, 240, 1800, 20, Section.LAYOUT);
    private static final NumberProperty VISIBLE =
            new NumberProperty(key(ID, "visible"), "Visible degrees", 180.0, 45, 360, 15, Section.SCALE);
    private static final NumberProperty DOT_EVERY =
            new NumberProperty(key(ID, "dotEvery"), "Dot every (°)", 15.0, 5, 45, 5, Section.SCALE);
    private static final NumberProperty NAME_EVERY =
            new NumberProperty(key(ID, "nameEvery"), "Name every (°)", 45.0, 15, 90, 15, Section.SCALE);
    private static final NumberProperty NAME_SIZE =
            new NumberProperty(key(ID, "nameSize"), "Direction size", 21.0, 12, 48, 1, Section.TEXT);
    private static final NumberProperty LINE_WIDTH =
            new NumberProperty(key(ID, "lineWidth"), "Line width", 3.0, 1, 12, 1, Section.DETAILS);
    private static final NumberProperty DOT_SIZE =
            new NumberProperty(key(ID, "dotSize"), "Dot size", 8.0, 2, 24, 1, Section.DETAILS);
    private static final NumberProperty MARKER_SIZE =
            new NumberProperty(key(ID, "markerSize"), "Marker size", 18.0, 4, 50, 2, Section.DETAILS);

    /** From this part of the way to the end on, marks fade out. */
    private static final double FADE_FROM = 0.7;

    private final NumberReading reading;
    private final LaunchText text = new LaunchText(ID, 42, 20);

    LaunchCourseStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Launch course line", PanelLook.box(LaunchText.PLATE, 6, 14));
        this.reading = subject.number();
    }

    @Override
    protected boolean canFlip() {
        return false;
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(reading.properties());
        all.addAll(text.properties());
        all.addAll(List.of(ACCENT, Drawing.TRACK, WIDTH, VISIBLE, DOT_EVERY, NAME_EVERY, NAME_SIZE, LINE_WIDTH,
                DOT_SIZE, MARKER_SIZE));
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return text.applies(property, input, reading, true);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(input.get(WIDTH), lineY(input) + 22 + input.get(NAME_SIZE));
    }

    private double lineY(StyleInput input) {
        return text.valueFont(input).capitalHeight() + 22;
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        double middle = input.get(WIDTH) / 2;
        double baseline = text.valueFont(input).capitalHeight();
        String value = reading.text(input);
        Lettering font = LaunchText.fit(text.valueFont(input), middle * 0.7, value, "000");
        font.draw(g, value, middle - font.width(value) / 2, baseline, text.textColor(input));
        font.draw(g, reading.unit(input), middle + font.width(value) / 2, baseline, text.textColor(input));
        String label = text.label(input, reading);
        LaunchText.fit(text.labelFont(input), middle * 0.6, label).draw(g, label, 0, baseline, text.labelColor(input));

        Graphics2D line = (Graphics2D) g.create();
        line.translate(middle, lineY(input));
        Drawing.line(line, new Line2D.Double(-middle, 0, middle, 0), input.color(Drawing.TRACK),
                input.get(LINE_WIDTH));
        if (Double.isFinite(reading.value(input))) {
            paintMarks(line, input, reading.value(input));
            Color accent = input.color(ACCENT);
            paintDot(line, 0, input.get(MARKER_SIZE) * 1.8, Drawing.faded(accent, 0.3));
            paintDot(line, 0, input.get(MARKER_SIZE), accent);
        }
        line.dispose();
    }

    private void paintMarks(Graphics2D g, StyleInput input, double heading) {
        double half = input.get(WIDTH) / 2;
        double degrees = input.get(VISIBLE) / 2;
        Lettering font = text.valueFont(input).resized(
                input.get(NAME_SIZE) / text.valueFont(input).font().getSize2D());
        // Names stay inside the background.
        double nameEnd = half - font.width("000") / 2;
        int dotEvery = input.get(DOT_EVERY).intValue();
        int nameEvery = input.get(NAME_EVERY).intValue();
        for (int angle = (int) Math.ceil(heading - degrees); angle <= heading + degrees; angle++) {
            double x = (angle - heading) / degrees * half;
            double strength = Math.min(1, (1 - Math.abs(x) / half) / (1 - FADE_FROM));
            if (Math.floorMod(angle, dotEvery) == 0 && Math.abs(x) < half - input.get(DOT_SIZE) / 2) {
                paintDot(g, x, input.get(DOT_SIZE), Drawing.faded(text.labelColor(input), strength));
            }
            if (Math.floorMod(angle, nameEvery) == 0 && Math.abs(x) < nameEnd) {
                Color color = Math.floorMod(angle, 90) == 0 ? text.textColor(input) : text.labelColor(input);
                font.drawCentered(g, Compass.name(angle), x, 18 + input.get(NAME_SIZE) / 2,
                        Drawing.faded(color, strength));
            }
        }
    }

    private static void paintDot(Graphics2D g, double x, double size, Color color) {
        g.setColor(color);
        g.fill(new Ellipse2D.Double(x - size / 2, -size / 2, size, size));
    }
}
