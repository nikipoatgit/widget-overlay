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
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

/** An open arc of about 250 degrees around a large number, with both ends of the scale in the opening. */
final class GaugeStyle extends BaseStyle {

    private static final String ID = "gauge";
    private static final NumberProperty THICKNESS =
            new NumberProperty("gauge.thickness", "Arc width", 12.0, 2, 50, 2, Section.DETAILS);
    private static final NumberProperty SWEEP =
            new NumberProperty("gauge.sweep", "Arc length (°)", 250.0, 90, 360, 10, Section.DETAILS);
    private static final FlagProperty SCALE = new FlagProperty("gauge.scale", "Scale marks", true, Section.SCALE);
    private static final FlagProperty ENDS =
            new FlagProperty("gauge.ends", "Minimum and maximum", true, Section.SCALE);

    private static final double RADIUS = 120;
    private static final double LABEL_Y = 93;

    private final NumberReading reading;
    private final Limits limits;
    private final ArcColors colors;
    private final ArcText text;
    private final NumberProperty divisions;

    GaugeStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Gauge", PanelLook.none());
        this.reading = subject.number();
        this.limits = new Limits(subject);
        this.colors = new ArcColors(subject);
        this.text = new ArcText(ID, reading, 70);
        this.divisions = new NumberProperty("gauge.divisions", "Scale divisions", ArcDrawing.divisions(subject),
                1, 20, 1, Section.SCALE);
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(text.properties());
        all.addAll(limits.properties());
        all.addAll(colors.properties());
        all.addAll(List.of(ArcDrawing.TRACK, ArcDrawing.TIP_COLOR, THICKNESS, SWEEP,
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
        double thickness = input.get(THICKNESS);
        double arcBottom = ArcDrawing.y(RADIUS - thickness / 2, input.get(SWEEP) / 2) + thickness / 2;
        return new Size(2 * RADIUS, RADIUS + Math.max(LABEL_Y + 9, arcBottom));
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        g.translate(RADIUS, RADIUS);
        double thickness = input.get(THICKNESS);
        double sweep = input.get(SWEEP);
        double radius = RADIUS - thickness / 2;
        double value = reading.value(input);
        double fraction = limits.fraction(input, value);
        ArcDrawing.track(g, input, radius, -sweep / 2, sweep, thickness);
        if (Double.isFinite(value)) {
            ArcDrawing.fill(g, input, radius, -sweep / 2, sweep, thickness, limits.fraction(input, 0), fraction,
                    colors.of(input, fraction));
            ArcDrawing.tip(g, input, radius, sweep * (fraction - 0.5), thickness);
        }
        if (input.get(SCALE)) {
            ArcDrawing.ticks(g, radius - thickness / 2 - 5, -sweep / 2, sweep, input.get(divisions).intValue(),
                    input.color(ArcDrawing.LABEL));
        }
        text.paintValue(g, input, 0, -4, ArcText.MIDDLE, 2 * (RADIUS - thickness) - 34);
        text.paintUnit(g, input, 0, 45, ArcText.MIDDLE);
        paintOpening(g, input, radius, sweep);
    }

    /** The label between the ends of the scale. */
    private void paintOpening(Graphics2D g, StyleInput input, double radius, double sweep) {
        double labelWidth = 2 * RADIUS - 20;
        if (input.get(ENDS)) {
            Lettering lettering = Lettering.of(ArcDrawing.FONT, ArcDrawing.SCALE_TEXT);
            Color color = input.color(ArcDrawing.LABEL);
            String min = limits.numberAt(input, 0);
            String max = limits.numberAt(input, 1);
            double widest = Math.max(lettering.width(min), lettering.width(max));
            double x = Math.min(RADIUS - widest / 2, Math.max(60, ArcDrawing.x(radius, Math.min(130, sweep / 2))));
            lettering.drawCentered(g, min, -x, LABEL_Y, color);
            lettering.drawCentered(g, max, x, LABEL_Y, color);
            labelWidth = 2 * x - widest - 24;
        }
        text.paintLabel(g, input, 0, LABEL_Y, ArcText.MIDDLE, labelWidth);
    }
}
