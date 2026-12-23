package com.nikipo.ardupilotoverlay.overlay.style.hud;

import com.nikipo.ardupilotoverlay.overlay.style.BaseStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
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

import java.awt.Graphics2D;
import java.util.List;

/** The value inside a ring of dots; the dots light up as it grows and a short hand shows the exact place. */
final class HudDialStyle extends BaseStyle {

    private static final String ID = "hudDial";
    private static final NumberProperty DIAMETER =
            new NumberProperty(key(ID, "diameter"), "Diameter", 210.0, 120, 500, 10, Section.LAYOUT);
    private static final NumberProperty DOTS =
            new NumberProperty(key(ID, "dots"), "Dots", 21.0, 3, 61, 2, Section.SCALE);
    private static final NumberProperty DOT_SIZE =
            new NumberProperty(key(ID, "dotSize"), "Dot size", 8.0, 3, 24, 1, Section.DETAILS);
    private static final NumberProperty LENGTH =
            new NumberProperty(key(ID, "length"), "Ring length (°)", 270.0, 90, 340, 10, Section.SCALE);
    private static final FlagProperty HAND = new FlagProperty(key(ID, "hand"), "Hand", true, Section.DETAILS);
    private static final ColorProperty HAND_COLOR = Drawing.accent(HudLook.WHITE);

    private final NumberReading reading;
    private final HudText text;
    private final Limits limits;

    HudDialStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Dotted dial", PanelLook.none());
        this.reading = subject.number();
        this.text = new HudText(ID, subject, HudLook.GREEN, 50, true);
        this.limits = new Limits(subject);
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = text.properties();
        all.addAll(limits.properties());
        all.addAll(List.of(DIAMETER, HudLook.TRACK, HAND_COLOR, DOTS, DOT_SIZE, LENGTH, HAND, HudLook.lineWidth()));
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return property == HAND_COLOR || property == HudLook.lineWidth() ? input.get(HAND)
                : text.applies(property, input);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        double outer = input.get(DIAMETER) / 2;
        double label = text.captionHeight(input);
        return new Size(2 * outer, Math.max(2 * outer, label > 0 ? outer + captionTop(input) + label : 0));
    }

    /** Below the last dots, measured from the centre. */
    private static double captionTop(StyleInput input) {
        double radius = (input.get(DIAMETER) - input.get(DOT_SIZE)) / 2;
        return -Math.cos(Math.toRadians(input.get(LENGTH) / 2)) * radius + input.get(DOT_SIZE) / 2 + 10;
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        double outer = input.get(DIAMETER) / 2;
        double dotSize = input.get(DOT_SIZE);
        double radius = outer - dotSize / 2;
        double length = input.get(LENGTH);
        double value = reading.value(input);
        double fraction = limits.fraction(input, value);
        g.translate(outer, outer);

        int dots = input.get(DOTS).intValue();
        for (int i = 0; i < dots; i++) {
            double part = i / (dots - 1.0);
            double angle = Math.toRadians(length * (part - 0.5));
            boolean reached = Double.isFinite(value) && part <= fraction;
            HudLook.dot(g, Math.sin(angle) * radius, -Math.cos(angle) * radius, dotSize,
                    reached ? text.color(input) : input.color(HudLook.TRACK));
        }
        if (input.get(HAND) && Double.isFinite(value)) {
            double tip = radius - dotSize / 2 - 6;
            Drawing.tick(g, length * (fraction - 0.5), tip - outer * 0.16, tip, input.get(HudLook.lineWidth()) + 2,
                    input.color(HAND_COLOR));
        }

        HudValue shown = text.fittingNumber(input, 1.2 * outer);
        shown.font().drawCentered(g, shown.text(), 0, 0, text.color(input));
        shown.unitFont().drawCentered(g, shown.unit(), 0, shown.height() / 2 + 24, text.labelColor(input));
        text.paintCaption(g, input, -outer, captionTop(input), 2 * outer, 0.5);
    }
}
