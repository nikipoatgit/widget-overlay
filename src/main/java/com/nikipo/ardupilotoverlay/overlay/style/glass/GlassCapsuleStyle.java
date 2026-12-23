package com.nikipo.ardupilotoverlay.overlay.style.glass;

import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Icon;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.Reading;
import com.nikipo.ardupilotoverlay.overlay.style.StatusReading;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

/** A glass capsule with the icon in a tinted circle, and a small label above the value. */
final class GlassCapsuleStyle extends GlassStyle {

    private static final String ID = "glassCapsule";
    private static final FlagProperty SHOW_ICON =
            new FlagProperty(key(ID, "icon"), "Show icon", true, Section.CONTENT);
    private static final NumberProperty VALUE_SIZE =
            new NumberProperty(key(ID, "valueSize"), "Value size", 38.0, 16, 120, 2, Section.TEXT);
    private static final NumberProperty LABEL_SIZE =
            new NumberProperty(key(ID, "labelSize"), "Label size", 18.0, 10, 60, 1, Section.TEXT);
    private static final NumberProperty CIRCLE =
            new NumberProperty(key(ID, "circle"), "Icon circle size", 64.0, 30, 160, 2, Section.DETAILS);

    private static final double GAP = 14;
    private static final double ROW_GAP = 10;
    /** Keeps the text away from the round ends. */
    private static final double END = 18;

    private final Reading reading;
    private final Icon icon;

    GlassCapsuleStyle(Subject subject) {
        super(ID, "Icon capsule", GlassSurface.box(42, 10));
        this.reading = subject.reading();
        this.icon = subject.icon();
    }

    @Override
    List<StyleProperty<?>> ownProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(reading.properties());
        all.addAll(List.of(SHOW_LABEL, SHOW_ICON, Drawing.TEXT, LABEL_COLOR, VALUE_SIZE, LABEL_SIZE, CIRCLE));
        // States colour their icon, everything else uses the accent.
        all.addAll(reading instanceof StatusReading ? STATES.properties() : List.of(ACCENT));
        return all;
    }

    @Override
    boolean ownApplies(StyleProperty<?> property, StyleInput input) {
        if (property == reading.label() || property == LABEL_COLOR || property == LABEL_SIZE) {
            return input.get(SHOW_LABEL);
        }
        return property != ACCENT && property != CIRCLE && !STATES.properties().contains(property)
                || input.get(SHOW_ICON);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        GlassValue value = value(input);
        double text = Math.max(value.width(), labelFont(input).width(label(input)));
        return new Size(textLeft(input) + text + END,
                Math.max(input.get(SHOW_ICON) ? input.get(CIRCLE) : 0, textHeight(input, value) + 8));
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        double height = contentSize(input).height();
        if (input.get(SHOW_ICON)) {
            double circle = input.get(CIRCLE);
            paintBubble(g, icon, 0, (height - circle) / 2, circle, iconColor(input));
        }
        GlassValue value = value(input);
        double left = textLeft(input);
        double textHeight = textHeight(input, value);
        double top = (height - textHeight) / 2;
        Lettering labelFont = labelFont(input);
        labelFont.draw(g, label(input), left, top + labelFont.capitalHeight(), input.color(LABEL_COLOR));
        value.draw(g, left, top + textHeight, input.color(Drawing.TEXT));
    }

    private Color iconColor(StyleInput input) {
        return reading instanceof StatusReading status ? STATES.of(input, status.level(input)) : input.color(ACCENT);
    }

    private GlassValue value(StyleInput input) {
        return GlassValue.of(reading, input, lettering(input, input.get(VALUE_SIZE)));
    }

    private String label(StyleInput input) {
        return input.get(SHOW_LABEL) ? input.get(reading.label()) : "";
    }

    private static Lettering labelFont(StyleInput input) {
        return Lettering.label(input.get(LABEL_SIZE));
    }

    private static double textLeft(StyleInput input) {
        return input.get(SHOW_ICON) ? input.get(CIRCLE) + GAP : END;
    }

    private double textHeight(StyleInput input, GlassValue value) {
        return value.height() + (label(input).isEmpty() ? 0 : labelFont(input).capitalHeight() + ROW_GAP);
    }
}
