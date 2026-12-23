package com.nikipo.ardupilotoverlay.overlay.style.arc;

import com.nikipo.ardupilotoverlay.overlay.style.BaseStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.Limits;
import com.nikipo.ardupilotoverlay.overlay.style.NumberReading;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ChoiceProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

/** A tall arc that hugs the side of the video and fills upwards, with the text in its hollow. */
final class ArcSideStyle extends BaseStyle {

    private static final String ID = "arcSide";
    private static final NumberProperty THICKNESS =
            new NumberProperty(key(ID, "thickness"), "Arc width", 10.0, 2, 40, 2, Section.DETAILS);
    private static final NumberProperty BEND =
            new NumberProperty(key(ID, "bend"), "Bend of the arc (°)", 110.0, 40, 170, 10, Section.DETAILS);
    private static final NumberProperty HEIGHT =
            new NumberProperty(key(ID, "height"), "Arc height", 236.0, 180, 700, 10, Section.LAYOUT);
    private static final FlagProperty SCALE =
            new FlagProperty(key(ID, "scale"), "Scale marks", true, Section.SCALE);
    private static final FlagProperty ENDS =
            new FlagProperty(key(ID, "ends"), "Minimum and maximum", true, Section.SCALE);

    private static final double TEXT_GAP = 36;

    private final NumberReading reading;
    private final Limits limits;
    private final ArcColors colors;
    private final ArcText text;
    private final ChoiceProperty side;
    private final NumberProperty divisions;

    ArcSideStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Side arc", PanelLook.none());
        this.reading = subject.number();
        this.limits = new Limits(subject);
        this.colors = new ArcColors(subject);
        this.text = new ArcText(ID, reading, 64);
        this.side = new ChoiceProperty(key(ID, "side"), "Arc on the", subject.right() ? "Right" : "Left",
                List.of("Left", "Right"), Section.LAYOUT);
        this.divisions = new NumberProperty(key(ID, "divisions"), "Scale divisions", ArcDrawing.divisions(subject),
                1, 20, 1, Section.SCALE);
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(text.properties());
        all.addAll(limits.properties());
        all.addAll(colors.properties());
        all.addAll(List.of(ArcDrawing.TRACK, ArcDrawing.TIP_COLOR, side, HEIGHT, BEND, THICKNESS,
                ArcDrawing.SHADING, ArcDrawing.TIP, SCALE, divisions, ENDS));
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return property == divisions ? input.get(SCALE)
                : property == ArcDrawing.TIP_COLOR ? input.get(ArcDrawing.TIP)
                        : text.applies(property, input, input.get(SCALE) || input.get(ENDS));
    }

    @Override
    protected Size contentSize(StyleInput input) {
        // Room for both ends of the scale, so the size stays the same while the value changes.
        int decimals = input.get(reading.decimals()).intValue();
        double number = text.width(input, reading.text(input));
        for (int end = 0; end <= 1; end++) {
            number = Math.max(number, text.width(input, NumberReading.format(limits.valueAt(input, end), decimals)));
        }
        double inner = textStart(input) + Math.max(number, text.labelWidth(input));
        return new Size(Math.max(inner, depth(input) + 70), input.get(HEIGHT));
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        boolean right = input.get(side).equals("Right");
        double width = contentSize(input).width();
        double thickness = input.get(THICKNESS);
        double radius = radius(input);
        double sweep = right ? -input.get(BEND) : input.get(BEND);
        double from = (right ? 90 : -90) - sweep / 2;
        double value = reading.value(input);
        double fraction = limits.fraction(input, value);

        Graphics2D arc = (Graphics2D) g.create();
        arc.translate(right ? width - radius - thickness / 2 : radius + thickness / 2, input.get(HEIGHT) / 2);
        ArcDrawing.track(arc, input, radius, from, sweep, thickness);
        if (Double.isFinite(value)) {
            ArcDrawing.fill(arc, input, radius, from, sweep, thickness, limits.fraction(input, 0), fraction,
                    colors.of(input, fraction));
            ArcDrawing.tip(arc, input, radius, from + sweep * fraction, thickness);
        }
        if (input.get(SCALE)) {
            ArcDrawing.ticks(arc, radius - thickness / 2 - 5, from, sweep, input.get(divisions).intValue(),
                    input.color(ArcDrawing.LABEL));
        }
        arc.dispose();

        double anchor = right ? ArcText.RIGHT : ArcText.LEFT;
        double x = right ? width - textStart(input) : textStart(input);
        double middle = input.get(HEIGHT) / 2;
        double half = text.valueHeight(input) / 2;
        text.paintLabel(g, input, x, middle - half - 21, anchor, Double.MAX_VALUE);
        text.paintValue(g, input, x, middle, anchor, Double.MAX_VALUE);
        text.paintUnit(g, input, x, middle + half + 23, anchor);
        if (input.get(ENDS)) {
            double endX = depth(input) + 16;
            paintEnd(g, input, 1, right ? width - endX : endX, thickness / 2 + 3, anchor);
            paintEnd(g, input, 0, right ? width - endX : endX, input.get(HEIGHT) - thickness / 2 - 3, anchor);
        }
    }

    private void paintEnd(Graphics2D g, StyleInput input, double fraction, double x, double middle, double anchor) {
        ArcText.draw(g, Lettering.of(ArcDrawing.FONT, ArcDrawing.SCALE_TEXT),
                Limits.number(limits.valueAt(input, fraction)), x, middle, anchor,
                input.color(ArcDrawing.LABEL));
    }

    /** Of the middle of the line, so that the round ends touch the upper and lower edge. */
    private static double radius(StyleInput input) {
        return (input.get(HEIGHT) - input.get(THICKNESS)) / 2 / Math.sin(Math.toRadians(input.get(BEND) / 2));
    }

    /** How far the ends of the arc reach inwards. */
    private static double depth(StyleInput input) {
        return radius(input) * (1 - Math.cos(Math.toRadians(input.get(BEND) / 2))) + input.get(THICKNESS);
    }

    private static double textStart(StyleInput input) {
        return input.get(THICKNESS) + TEXT_GAP;
    }
}
