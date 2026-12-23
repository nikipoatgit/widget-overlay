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

import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

/** A fine half circle with its scale outside, on which a dot travels above the number. */
final class ArcDomeStyle extends BaseStyle {

    private static final String ID = "arcDome";
    private static final NumberProperty THICKNESS =
            new NumberProperty(key(ID, "thickness"), "Line width", 5.0, 2, 24, 1, Section.DETAILS);
    private static final NumberProperty DOT =
            new NumberProperty(key(ID, "dot"), "Marker size", 22.0, 6, 40, 2, Section.DETAILS);
    private static final NumberProperty SWEEP =
            new NumberProperty(key(ID, "sweep"), "Arc length (°)", 180.0, 100, 220, 10, Section.DETAILS);
    private static final FlagProperty NUMBERS =
            new FlagProperty(key(ID, "numbers"), "Scale numbers", true, Section.SCALE);

    private static final double RADIUS = 122;
    private static final double SIDE = 54;
    private static final double TOP = 34;
    private static final double BELOW = 62;

    private final NumberReading reading;
    private final Limits limits;
    private final ArcText text;
    private final NumberProperty divisions;

    ArcDomeStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Half arc", PanelLook.none());
        this.reading = subject.number();
        this.limits = new Limits(subject);
        this.text = new ArcText(ID, reading, 76);
        this.divisions = new NumberProperty(key(ID, "divisions"), "Scale divisions", ArcDrawing.divisions(subject),
                1, 20, 1, Section.SCALE);
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(text.properties());
        all.addAll(limits.properties());
        all.addAll(List.of(ArcDrawing.ACCENT, ArcDrawing.TRACK, ArcDrawing.TIP_COLOR, THICKNESS, DOT, SWEEP,
                ArcDrawing.SHADING, divisions, NUMBERS));
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return text.applies(property, input, input.get(NUMBERS));
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(2 * (RADIUS + SIDE), TOP + RADIUS + BELOW);
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        g.translate(RADIUS + SIDE, TOP + RADIUS);
        double thickness = input.get(THICKNESS);
        double sweep = input.get(SWEEP);
        double value = reading.value(input);
        double fraction = limits.fraction(input, value);
        ArcDrawing.track(g, input, RADIUS, -sweep / 2, sweep, thickness);
        paintScale(g, input, sweep);
        if (Double.isFinite(value)) {
            ArcDrawing.fill(g, input, RADIUS, -sweep / 2, sweep, thickness, limits.fraction(input, 0), fraction,
                    input.color(ArcDrawing.ACCENT));
            double angle = sweep * (fraction - 0.5);
            ArcDrawing.dot(g, RADIUS, angle, input.get(DOT), input.color(ArcDrawing.TIP_COLOR));
            ArcDrawing.dot(g, RADIUS, angle, input.get(DOT) * 0.5, input.color(ArcDrawing.ACCENT));
        }
        text.paintValue(g, input, 0, -36, ArcText.MIDDLE, 2 * RADIUS - 50);
        text.paintUnit(g, input, 0, 16, ArcText.MIDDLE);
        text.paintLabel(g, input, 0, 50, ArcText.MIDDLE, 2 * RADIUS + 40);
    }

    private void paintScale(Graphics2D g, StyleInput input, double sweep) {
        int count = input.get(divisions).intValue();
        for (int i = 0; i <= count; i++) {
            double angle = sweep * ((double) i / count - 0.5);
            ArcDrawing.dot(g, RADIUS, angle, input.get(THICKNESS) + 3, input.color(ArcDrawing.TEXT));
            if (input.get(NUMBERS)) {
                String number = Limits.number(limits.valueAt(input, (double) i / count));
                Lettering lettering = ArcDrawing.scaleFont(number, SIDE - 16);
                // Wide numbers move further out at the sides, so the gap to the arc looks the same everywhere.
                double distance = RADIUS + 15 + 6
                        + Math.abs(Math.sin(Math.toRadians(angle))) * (lettering.width(number) / 2 - 5);
                lettering.drawCentered(g, number, ArcDrawing.x(distance, angle), ArcDrawing.y(distance, angle),
                        input.color(ArcDrawing.LABEL));
            }
        }
    }
}
