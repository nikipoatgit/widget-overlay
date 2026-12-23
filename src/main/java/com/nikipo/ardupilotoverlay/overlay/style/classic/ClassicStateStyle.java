package com.nikipo.ardupilotoverlay.overlay.style.classic;

import com.nikipo.ardupilotoverlay.overlay.style.BaseStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.StateColors;
import com.nikipo.ardupilotoverlay.overlay.style.StatusReading;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.util.ArrayList;
import java.util.List;

/** What both state flags have in common: a flag in the colour of the state with dark text on it. */
abstract class ClassicStateStyle extends BaseStyle {

    private static final StateColors COLORS =
            new StateColors("#d9d4c8ff", "#8fc1dbff", ClassicInk.GREEN, ClassicInk.AMBER, ClassicInk.CORAL);
    private static final ColorProperty TEXT =
            new ColorProperty("classic.flagText", "Text on the flag", "#15171bff", Section.COLORS);

    final StatusReading reading;
    final NumberProperty valueSize;

    ClassicStateStyle(StyleCategory category, String id, String name, Subject subject, double valueSize,
                      PanelLook look) {
        super(category, id, name, look);
        this.reading = subject.status();
        this.valueSize = new NumberProperty(key(id, "valueSize"), "Text size", valueSize, 16, 100, 2, Section.TEXT);
    }

    /** What only this flag has. */
    abstract List<StyleProperty<?>> ownProperties();

    @Override
    protected final List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(reading.properties());
        all.addAll(List.of(ClassicParts.SHOW_LABEL, TEXT, ClassicInk.DARK.label()));
        all.addAll(COLORS.properties());
        all.addAll(List.of(ClassicParts.FONT, valueSize, ClassicParts.LABEL_SIZE));
        all.addAll(ownProperties());
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return property != reading.label() && property != ClassicInk.DARK.label()
                && property != ClassicParts.LABEL_SIZE || input.get(ClassicParts.SHOW_LABEL);
    }

    /** Fills the flag. A missing state leaves it empty. */
    void paintFlag(Graphics2D g, StyleInput input, Shape flag) {
        Color color = COLORS.of(input, reading.level(input));
        g.setColor(input.value() == null ? Drawing.faded(color, 0.3) : color);
        g.fill(flag);
    }

    Color textColor(StyleInput input) {
        return input.color(input.value() == null ? ClassicInk.DARK.label() : TEXT);
    }
}
