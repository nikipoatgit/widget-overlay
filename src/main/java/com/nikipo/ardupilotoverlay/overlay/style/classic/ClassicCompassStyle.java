package com.nikipo.ardupilotoverlay.overlay.style.classic;

import com.nikipo.ardupilotoverlay.overlay.style.BaseStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.NumberReading;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

/** What the compass instruments have in common: a rose, a number and a label. */
abstract class ClassicCompassStyle extends BaseStyle {

    static final ClassicInk INK = ClassicInk.DARK;

    final NumberReading reading;
    final ClassicRose rose;
    private final NumberProperty valueSize;
    private final boolean labelled;

    /** @param labelled false if there is no room for a label */
    ClassicCompassStyle(StyleCategory category, String id, String name, Subject subject, ClassicRose rose,
                        double valueSize, boolean labelled, PanelLook look) {
        super(category, id, name, look);
        this.reading = subject.number();
        this.rose = rose;
        this.labelled = labelled;
        this.valueSize = new NumberProperty(key(id, "valueSize"), "Number size", valueSize, 16, 80, 2, Section.TEXT);
    }

    @Override
    protected final boolean canFlip() {
        return false;
    }

    /** What only this instrument has. */
    abstract List<StyleProperty<?>> ownProperties();

    @Override
    protected final List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(reading.properties());
        all.add(INK.text());
        all.addAll(rose.properties());
        all.addAll(ownProperties());
        all.addAll(List.of(ClassicParts.FONT, valueSize));
        if (labelled) {
            all.addAll(List.of(ClassicParts.SHOW_LABEL, INK.label(), ClassicParts.LABEL_SIZE));
        } else {
            all.remove(reading.label());
        }
        return all;
    }

    @Override
    protected final boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return property != reading.label() && property != INK.label() && property != ClassicParts.LABEL_SIZE
                || input.get(ClassicParts.SHOW_LABEL);
    }

    boolean hasValue(StyleInput input) {
        return Double.isFinite(reading.value(input));
    }

    /** Draws the number so that its digits are centred and the degree sign hangs over. */
    void paintValue(Graphics2D g, StyleInput input, double x, double y, double maxWidth) {
        String text = reading.text(input);
        String unit = reading.unit(input);
        Lettering font = ClassicParts.fitted(input, input.get(valueSize), text + unit, maxWidth);
        double width = font.width(text);
        double baseline = y + font.capitalHeight() / 2;
        // Longer units than the degree sign are centred together with the number.
        double left = x - (unit.length() > 1 ? font.width(text + unit) : width) / 2;
        font.draw(g, text, left, baseline, input.color(INK.text()));
        font.draw(g, unit, left + width, baseline, input.color(INK.text()));
    }

    void paintLabel(Graphics2D g, StyleInput input, double x, double y, double maxWidth) {
        if (input.get(ClassicParts.SHOW_LABEL)) {
            ClassicParts.wrappedCaption(g, input, input.get(reading.label()), x, y, maxWidth,
                    input.color(INK.label()));
        }
    }
}
