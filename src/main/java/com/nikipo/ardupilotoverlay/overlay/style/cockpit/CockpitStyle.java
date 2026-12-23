package com.nikipo.ardupilotoverlay.overlay.style.cockpit;

import com.nikipo.ardupilotoverlay.overlay.style.BaseStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.LevelColors;
import com.nikipo.ardupilotoverlay.overlay.style.NumberReading;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.StateColors;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ChoiceProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.List;

/** The number, label and lettering that all cockpit instruments have in common. */
abstract class CockpitStyle extends BaseStyle {

    /** Dark glass, dense enough for small text over snow. */
    static final String GLASS = "#0b121bb3";

    static final ColorProperty TEXT = Drawing.TEXT;
    static final ColorProperty LABEL_COLOR = Drawing.labelColor("#ffffffd0");
    static final ColorProperty ACCENT = Drawing.accent("#6fd6ecff");

    static final LevelColors LEVELS = new LevelColors("#6cc88cff", "#f2b544ff", "#f28072ff");
    static final StateColors STATES =
            new StateColors("#f4f7faff", "#7fdcefff", "#7ad69aff", "#f2b544ff", "#f28072ff");

    final NumberReading reading;
    private final ChoiceProperty font;
    private final FlagProperty showLabel;

    CockpitStyle(StyleCategory category, String id, String name, PanelLook look, Subject subject) {
        super(category, id, name, look);
        this.reading = subject.number();
        this.font = font(id);
        this.showLabel = new FlagProperty("showLabel", "Show label", true, Section.CONTENT);
    }

    static ChoiceProperty font(String styleId) {
        return new ChoiceProperty(key(styleId, "font"), "Font", "B612", Lettering.NAMES, Section.TEXT);
    }

    /** Whether there is a place for the label. A compass strip explains itself. */
    boolean hasLabel() {
        return true;
    }

    /** The settings of the instrument itself. */
    abstract List<StyleProperty<?>> instrumentProperties();

    @Override
    protected final List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(reading.properties());
        if (hasLabel()) {
            all.add(showLabel);
        } else {
            all.remove(reading.label());
        }
        all.addAll(List.of(TEXT, LABEL_COLOR, font));
        all.addAll(instrumentProperties());
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return property != reading.label() || input.get(showLabel);
    }

    /** The label, or nothing when the user hides it. */
    final String label(StyleInput input) {
        return input.get(showLabel) ? input.get(reading.label()) : "";
    }

    final Lettering lettering(StyleInput input, double size) {
        return Lettering.of(input.get(font), size);
    }

    /** Lettering for the value that fits the room, and stays the same while the digits change. */
    final Lettering valueLettering(StyleInput input, double size, double room) {
        String usual = NumberReading.format(888, input.get(reading.decimals()).intValue());
        Lettering wanted = lettering(input, size);
        double widest = Math.max(wanted.width(usual), wanted.width(reading.text(input)));
        return widest > room ? lettering(input, size * room / widest) : wanted;
    }

    /** Small capitals, made smaller when the text would not fit. */
    static Lettering labelLettering(String text, double size, double room) {
        return Lettering.label(size).fitting(text, room);
    }

    static void drawRight(Graphics2D g, Lettering font, String text, double right, double baseline, Color color) {
        font.draw(g, text, right - font.width(text), baseline, color);
    }

    /** A closed outline through points given as x, y, x, y. */
    static Path2D polygon(double... points) {
        Path2D path = new Path2D.Double();
        path.moveTo(points[0], points[1]);
        for (int i = 2; i < points.length; i += 2) {
            path.lineTo(points[i], points[i + 1]);
        }
        path.closePath();
        return path;
    }
}
