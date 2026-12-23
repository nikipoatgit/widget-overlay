package com.nikipo.ardupilotoverlay.overlay.style.glass;

import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.StatusReading;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ChoiceProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.util.ArrayList;
import java.util.List;

/** A slim pill with a light in the colour of the state in front of its name. */
final class GlassPillStyle extends GlassStyle {

    private static final String ID = "glassPill";
    private static final FlagProperty SHOW_LABEL =
            new FlagProperty("showLabel", "Show label", false, Section.CONTENT);
    private static final NumberProperty TEXT_SIZE =
            new NumberProperty(key(ID, "textSize"), "Text size", 34.0, 16, 120, 2, Section.TEXT);
    private static final NumberProperty DOT =
            new NumberProperty(key(ID, "dot"), "Light size", 16.0, 0, 60, 2, Section.DETAILS);
    private static final NumberProperty TINT =
            new NumberProperty(key(ID, "tint"), "Tint of the glass (%)", 0.0, 0, 80, 5, Section.BACKGROUND);
    private static final ChoiceProperty COLORED = new ChoiceProperty(key(ID, "colored"), "Coloured part", "Light",
            List.of("Light", "Light and text"), Section.DETAILS);

    private static final double GAP = 16;
    private static final double END = 14;

    private final StatusReading reading;

    GlassPillStyle(Subject subject) {
        super(ID, "State pill", GlassSurface.box(40, 16));
        this.reading = subject.status();
    }

    @Override
    List<StyleProperty<?>> ownProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(reading.properties());
        all.addAll(List.of(SHOW_LABEL, Drawing.TEXT, LABEL_COLOR, TINT, TEXT_SIZE, DOT, COLORED));
        all.addAll(STATES.properties());
        return all;
    }

    @Override
    boolean ownApplies(StyleProperty<?> property, StyleInput input) {
        if (property == reading.label() || property == LABEL_COLOR) {
            return input.get(SHOW_LABEL);
        }
        return property != Drawing.TEXT || input.get(COLORED).equals("Light");
    }

    @Override
    protected void paintBackground(Graphics2D g, StyleInput input, Shape shape) {
        super.paintBackground(g, input, shape);
        g.setColor(Drawing.faded(stateColor(input), input.get(TINT) / 100));
        g.fill(shape);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        Lettering font = lettering(input, input.get(TEXT_SIZE));
        return new Size(textLeft(input) + font.width(reading.text(input)) + END,
                Math.max(input.get(DOT), font.capitalHeight() + 6));
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        double height = contentSize(input).height();
        double dot = input.get(DOT);
        Color color = stateColor(input);
        // A wider, weaker circle makes the dot look lit.
        g.setColor(Drawing.faded(color, 0.28));
        g.fill(new Ellipse2D.Double(END - dot * 0.4, height / 2 - dot * 0.9, dot * 1.8, dot * 1.8));
        g.setColor(color);
        g.fill(new Ellipse2D.Double(END, (height - dot) / 2, dot, dot));

        Lettering labelFont = labelFont(input);
        labelFont.draw(g, label(input), labelLeft(input), (height + labelFont.capitalHeight()) / 2,
                input.color(LABEL_COLOR));
        Lettering font = lettering(input, input.get(TEXT_SIZE));
        font.draw(g, reading.text(input), textLeft(input), (height + font.capitalHeight()) / 2,
                input.get(COLORED).equals("Light") ? input.color(Drawing.TEXT) : color);
    }

    private Color stateColor(StyleInput input) {
        return STATES.of(input, reading.level(input));
    }

    private String label(StyleInput input) {
        return input.get(SHOW_LABEL) ? input.get(reading.label()) : "";
    }

    private static Lettering labelFont(StyleInput input) {
        return Lettering.label(Math.max(17, input.get(TEXT_SIZE) * 0.55));
    }

    private static double labelLeft(StyleInput input) {
        return END + (input.get(DOT) > 0 ? input.get(DOT) + GAP : 0);
    }

    private double textLeft(StyleInput input) {
        String label = label(input);
        return labelLeft(input) + (label.isEmpty() ? 0 : labelFont(input).width(label) + GAP);
    }
}
