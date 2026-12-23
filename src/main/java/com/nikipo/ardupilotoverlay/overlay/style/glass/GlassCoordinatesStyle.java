package com.nikipo.ardupilotoverlay.overlay.style.glass;

import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Icon;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.PositionReading;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Graphics2D;
import java.awt.geom.Line2D;
import java.util.ArrayList;
import java.util.List;

/** A pane with latitude and longitude in two rows, divided by a fine line. */
final class GlassCoordinatesStyle extends GlassStyle {

    private static final String ID = "glassCoordinates";
    private static final FlagProperty NAMES =
            new FlagProperty(key(ID, "names"), "Show LAT and LON", true, Section.CONTENT);
    private static final FlagProperty SHOW_ICON =
            new FlagProperty(key(ID, "icon"), "Show icon", true, Section.CONTENT);
    private static final FlagProperty DIVIDER =
            new FlagProperty(key(ID, "divider"), "Line between the rows", true, Section.DETAILS);
    private static final NumberProperty TEXT_SIZE =
            new NumberProperty(key(ID, "textSize"), "Text size", 30.0, 16, 100, 2, Section.TEXT);
    private static final NumberProperty ROW_GAP =
            new NumberProperty(key(ID, "rowGap"), "Row distance", 30.0, 10, 100, 2, Section.LAYOUT);

    private static final double CIRCLE = 64;
    private static final double GAP = 18;

    private final PositionReading reading;
    private final Icon icon;

    GlassCoordinatesStyle(Subject subject) {
        super(ID, "Two rows", GlassSurface.box(28, 22));
        this.reading = subject.position();
        this.icon = subject.icon();
    }

    @Override
    List<StyleProperty<?>> ownProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(reading.properties());
        all.remove(reading.label());
        all.addAll(List.of(NAMES, SHOW_ICON, Drawing.TEXT, LABEL_COLOR, ACCENT, TRACK, TEXT_SIZE, ROW_GAP, DIVIDER));
        return all;
    }

    @Override
    boolean ownApplies(StyleProperty<?> property, StyleInput input) {
        return (property != LABEL_COLOR || input.get(NAMES)) && (property != ACCENT || input.get(SHOW_ICON))
                && (property != TRACK || input.get(DIVIDER));
    }

    @Override
    protected Size contentSize(StyleInput input) {
        Lettering font = lettering(input, input.get(TEXT_SIZE));
        double values = Math.max(font.width(reading.latitude(input)), font.width(reading.longitude(input)));
        return new Size(rowLeft(input) + nameWidth(input) + values,
                Math.max(input.get(SHOW_ICON) ? CIRCLE : 0, 2 * font.capitalHeight() + input.get(ROW_GAP)));
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        Size size = contentSize(input);
        if (input.get(SHOW_ICON)) {
            paintBubble(g, icon, 0, (size.height() - CIRCLE) / 2, CIRCLE, input.color(ACCENT));
        }
        double distance = (lettering(input, input.get(TEXT_SIZE)).capitalHeight() + input.get(ROW_GAP)) / 2;
        double middle = size.height() / 2;
        paintRow(g, input, "LAT", reading.latitude(input), middle - distance, size.width());
        paintRow(g, input, "LON", reading.longitude(input), middle + distance, size.width());
        if (input.get(DIVIDER)) {
            Drawing.line(g, new Line2D.Double(rowLeft(input), middle, size.width(), middle), input.color(TRACK), 2);
        }
    }

    private void paintRow(Graphics2D g, StyleInput input, String name, String value, double y, double right) {
        if (input.get(NAMES)) {
            Lettering font = nameFont(input);
            font.draw(g, name, rowLeft(input), y + font.capitalHeight() / 2, input.color(LABEL_COLOR));
        }
        Lettering font = lettering(input, input.get(TEXT_SIZE));
        font.draw(g, value, right - font.width(value), y + font.capitalHeight() / 2, input.color(Drawing.TEXT));
    }

    private static double rowLeft(StyleInput input) {
        return input.get(SHOW_ICON) ? CIRCLE + GAP : 0;
    }

    private static Lettering nameFont(StyleInput input) {
        return Lettering.label(Math.max(17, input.get(TEXT_SIZE) * 0.62));
    }

    private static double nameWidth(StyleInput input) {
        return input.get(NAMES) ? nameFont(input).width("LON") + GAP : 0;
    }
}
