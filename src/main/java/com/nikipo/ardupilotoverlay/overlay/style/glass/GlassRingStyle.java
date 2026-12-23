package com.nikipo.ardupilotoverlay.overlay.style.glass;

import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Icon;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.Limits;
import com.nikipo.ardupilotoverlay.overlay.style.NumberReading;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ChoiceProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.util.ArrayList;
import java.util.List;

/** A square pane with a slim ring that fills with the value, and the number inside it. */
final class GlassRingStyle extends GlassStyle {

    private static final String ID = "glassRing";
    private static final NumberProperty THICKNESS =
            new NumberProperty(key(ID, "thickness"), "Ring width", 9.0, 2, 30, 1, Section.DETAILS);
    /** Never longer than three quarters, because the caption stands below the ends. */
    private static final NumberProperty SWEEP =
            new NumberProperty(key(ID, "sweep"), "Ring length (°)", 270.0, 120, 270, 10, Section.DETAILS);
    private static final FlagProperty DOT =
            new FlagProperty(key(ID, "dot"), "Dot at the value", true, Section.DETAILS);
    private static final NumberProperty VALUE_SIZE =
            new NumberProperty(key(ID, "valueSize"), "Value size", 48.0, 16, 100, 2, Section.TEXT);
    private static final ChoiceProperty CAPTION = new ChoiceProperty(key(ID, "caption"), "Below the number",
            "Label", List.of("Label", "Icon", "Nothing"), Section.CONTENT);

    private static final double RADIUS = 88;

    private final NumberReading reading;
    private final Icon icon;
    private final Limits limits;
    private final boolean warns;

    GlassRingStyle(Subject subject) {
        super(ID, "Slim ring", GlassSurface.box(44, 20));
        this.reading = subject.number();
        this.icon = subject.icon();
        this.limits = new Limits(subject);
        this.warns = subject.kind() == Subject.Kind.BATTERY || subject.kind() == Subject.Kind.SIGNAL;
    }

    @Override
    List<StyleProperty<?>> ownProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(reading.properties());
        all.addAll(limits.properties());
        all.addAll(List.of(CAPTION, Drawing.TEXT, LABEL_COLOR, TRACK, VALUE_SIZE, THICKNESS, SWEEP, DOT));
        all.addAll(warns ? LEVELS.properties() : List.of(ACCENT));
        return all;
    }

    @Override
    boolean ownApplies(StyleProperty<?> property, StyleInput input) {
        return property != reading.label() || input.get(CAPTION).equals("Label");
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(2 * RADIUS, 2 * RADIUS);
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        g.translate(RADIUS, RADIUS);
        paintRing(g, input);

        double room = 2 * (RADIUS - input.get(THICKNESS)) - 20;
        String text = reading.text(input);
        Lettering font = lettering(input, input.get(VALUE_SIZE));
        font.fitting(text, room).drawCentered(g, text, 0, -4, input.color(Drawing.TEXT));
        double below = font.capitalHeight() / 2 + 14;
        lettering(input, 22).drawCentered(g, reading.unit(input), 0, below + 4, input.color(Drawing.TEXT));

        double captionY = RADIUS - 8;
        if (input.get(CAPTION).equals("Label")) {
            String label = input.get(reading.label());
            label(label, 18, 2 * RADIUS).drawCentered(g, label, 0, captionY, input.color(LABEL_COLOR));
        } else if (input.get(CAPTION).equals("Icon")) {
            icon.draw(g, -15, captionY - 24, 30, input.color(LABEL_COLOR));
        }
    }

    private void paintRing(Graphics2D g, StyleInput input) {
        double thickness = input.get(THICKNESS);
        double radius = RADIUS - thickness / 2;
        double sweep = input.get(SWEEP);
        Drawing.arc(g, radius, -sweep / 2, sweep, thickness, BasicStroke.CAP_ROUND, input.color(TRACK));
        double value = reading.value(input);
        if (!Double.isFinite(value)) {
            return;
        }
        double fraction = limits.fraction(input, value);
        Color color = warns ? LEVELS.of(input, fraction) : input.color(ACCENT);
        Drawing.arc(g, radius, -sweep / 2, sweep * fraction, thickness, BasicStroke.CAP_ROUND, color);
        if (input.get(DOT)) {
            double angle = Math.toRadians(sweep * (fraction - 0.5));
            double dot = thickness * 0.8;
            g.setColor(input.color(Drawing.TEXT));
            g.fill(new Ellipse2D.Double(Math.sin(angle) * radius - dot, -Math.cos(angle) * radius - dot,
                    2 * dot, 2 * dot));
        }
    }
}
