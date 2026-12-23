package com.nikipo.ardupilotoverlay.overlay.style.launch;

import com.nikipo.ardupilotoverlay.overlay.style.AttitudeReading;
import com.nikipo.ardupilotoverlay.overlay.style.BaseStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.PositionReading;
import com.nikipo.ardupilotoverlay.overlay.style.Reading;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.util.ArrayList;
import java.util.List;

/** Quiet rows of a mission data block: the label, a dotted line and the value at the right edge. */
final class LaunchRowStyle extends BaseStyle {

    private static final String ID = "launchRow";
    private static final ColorProperty DOT_COLOR =
            new ColorProperty(key(ID, "dotColor"), "Dotted line", "#ffffff73", Section.COLORS);
    private static final NumberProperty WIDTH =
            new NumberProperty(key(ID, "width"), "Width", 380.0, 160, 1200, 20, Section.LAYOUT);
    private static final NumberProperty ROW_HEIGHT =
            new NumberProperty(key(ID, "rowHeight"), "Row height", 40.0, 20, 120, 2, Section.LAYOUT);
    private static final FlagProperty DOTS =
            new FlagProperty(key(ID, "dots"), "Show dotted line", true, Section.DETAILS);
    private static final NumberProperty DOT_DISTANCE =
            new NumberProperty(key(ID, "dotDistance"), "Dot distance", 10.0, 4, 40, 1, Section.DETAILS);
    private static final NumberProperty DOT_SIZE =
            new NumberProperty(key(ID, "dotSize"), "Dot size", 3.0, 1, 10, 1, Section.DETAILS);

    private static final double GAP = 12;

    private record Row(String label, String value, String unit) {
    }

    private final Reading reading;
    private final LaunchText text = new LaunchText(ID, 32, 21);

    LaunchRowStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Launch data row", PanelLook.box(LaunchText.PLATE, 6, 14));
        this.reading = subject.reading();
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(reading.properties());
        if (twoRows()) {
            // Each row has its own name.
            all.remove(reading.label());
        }
        all.addAll(text.properties());
        all.addAll(List.of(DOT_COLOR, WIDTH, ROW_HEIGHT, DOTS, DOT_DISTANCE, DOT_SIZE));
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        if (property == DOT_COLOR || property == DOT_DISTANCE || property == DOT_SIZE) {
            return input.get(DOTS);
        }
        return text.applies(property, input, reading, false);
    }

    private boolean twoRows() {
        return reading instanceof PositionReading || reading instanceof AttitudeReading;
    }

    private List<Row> rows(StyleInput input) {
        if (reading instanceof PositionReading position) {
            return List.of(new Row(name(input, "LATITUDE"), position.latitude(input), ""),
                    new Row(name(input, "LONGITUDE"), position.longitude(input), ""));
        }
        if (reading instanceof AttitudeReading) {
            return List.of(new Row(name(input, "ROLL"), LaunchAngle.ROLL.text(input), ""),
                    new Row(name(input, "PITCH"), LaunchAngle.PITCH.text(input), ""));
        }
        return List.of(new Row(text.label(input, reading), reading.text(input), reading.unit(input)));
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(input.get(WIDTH), input.get(ROW_HEIGHT) * (twoRows() ? 2 : 1));
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        double middle = input.get(ROW_HEIGHT) / 2;
        for (Row row : rows(input)) {
            paintRow(g, input, row, middle);
            middle += input.get(ROW_HEIGHT);
        }
    }

    private String name(StyleInput input, String name) {
        return text.showsLabel(input) ? name : "";
    }

    private void paintRow(Graphics2D g, StyleInput input, Row row, double middle) {
        double width = input.get(WIDTH);
        Lettering label = LaunchText.fit(text.labelFont(input), width * 0.55, row.label());
        double labelEnd = row.label().isEmpty() ? 0 : label.width(row.label()) + GAP;
        double baseline = middle + text.valueFont(input).capitalHeight() / 2;
        label.draw(g, row.label(), 0, middle + label.capitalHeight() / 2, text.labelColor(input));
        double left = text.paintValue(g, input, row.value(), row.unit(), "", width, baseline, LaunchText.RIGHT,
                width - labelEnd);
        if (input.get(DOTS)) {
            paintDots(g, input, labelEnd, left - GAP, middle);
        }
    }

    /** The dots have fixed places, so that they do not move with the digits. */
    private static void paintDots(Graphics2D g, StyleInput input, double from, double to, double y) {
        double size = input.get(DOT_SIZE);
        g.setColor(input.color(DOT_COLOR));
        for (double x = from + size / 2; x + size / 2 <= to; x += input.get(DOT_DISTANCE)) {
            g.fill(new Ellipse2D.Double(x - size / 2, y - size / 2, size, size));
        }
    }
}
