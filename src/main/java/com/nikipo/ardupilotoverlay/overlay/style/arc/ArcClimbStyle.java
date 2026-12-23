package com.nikipo.ardupilotoverlay.overlay.style.arc;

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

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Line2D;
import java.util.ArrayList;
import java.util.List;

/** A climb indicator: an arc open to the right that fills upwards or downwards from zero at its left. */
final class ArcClimbStyle extends BaseStyle {

    private static final String ID = "arcClimb";
    private static final ColorProperty DOWN =
            new ColorProperty(key(ID, "down"), "Descending", "#a5b4fcff", Section.COLORS);
    private static final NumberProperty THICKNESS =
            new NumberProperty(key(ID, "thickness"), "Arc width", 12.0, 2, 40, 2, Section.DETAILS);
    private static final NumberProperty SWEEP =
            new NumberProperty(key(ID, "sweep"), "Arc length (°)", 240.0, 120, 260, 10, Section.DETAILS);
    private static final FlagProperty SCALE =
            new FlagProperty(key(ID, "scale"), "Scale marks", true, Section.SCALE);
    private static final FlagProperty ENDS =
            new FlagProperty(key(ID, "ends"), "Minimum and maximum", true, Section.SCALE);
    private static final FlagProperty ARROW =
            new FlagProperty(key(ID, "arrow"), "Direction arrow", true, Section.DETAILS);

    private static final double RADIUS = 112;
    private static final double RIGHT = 92;
    /** Of the arc, pointing to the left. */
    private static final double ZERO = -90;

    private final NumberReading reading;
    private final Limits limits;
    private final ArcText text;
    private final NumberProperty divisions;

    ArcClimbStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Climb arc", PanelLook.none());
        this.reading = subject.number();
        this.limits = new Limits(subject);
        this.text = new ArcText(ID, reading, 58);
        this.divisions = new NumberProperty(key(ID, "divisions"), "Scale divisions", ArcDrawing.divisions(subject),
                2, 20, 2, Section.SCALE);
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(text.properties());
        all.addAll(limits.properties());
        all.addAll(List.of(ArcDrawing.ACCENT, DOWN, ArcDrawing.TRACK, ArcDrawing.TIP_COLOR, THICKNESS, SWEEP,
                ArcDrawing.SHADING, ArcDrawing.TIP, ARROW, SCALE, divisions, ENDS));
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
        return new Size(RADIUS + RIGHT, 2 * RADIUS);
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        g.translate(RADIUS, RADIUS);
        double thickness = input.get(THICKNESS);
        double radius = RADIUS - thickness / 2;
        double sweep = input.get(SWEEP);
        double from = ZERO - sweep / 2;
        double value = reading.value(input);
        double fraction = limits.fraction(input, value);
        Color color = input.color(value < 0 ? DOWN : ArcDrawing.ACCENT);

        ArcDrawing.track(g, input, radius, from, sweep, thickness);
        if (Double.isFinite(value)) {
            ArcDrawing.fill(g, input, radius, from, sweep, thickness, limits.fraction(input, 0), fraction, color);
            ArcDrawing.tip(g, input, radius, from + sweep * fraction, thickness);
        }
        if (input.get(SCALE)) {
            ArcDrawing.ticks(g, radius - thickness / 2 - 5, from, sweep, input.get(divisions).intValue(),
                    input.color(ArcDrawing.LABEL));
        }
        if (input.get(ENDS)) {
            paintEnds(g, input, radius, sweep);
        }
        text.paintLabel(g, input, -4, -42, ArcText.MIDDLE, 132);
        text.paintValue(g, input, -4, 0, ArcText.MIDDLE, 136);
        text.paintUnit(g, input, -4, 42, ArcText.MIDDLE);
        if (input.get(ARROW)) {
            paintArrow(g, reading.text(input), color, input);
        }
    }

    private void paintEnds(Graphics2D g, StyleInput input, double radius, double sweep) {
        // Just behind the round ends of the arc.
        double angle = Math.min(160, sweep / 2 + 16);
        for (int end = 0; end <= 1; end++) {
            double at = ZERO + (end == 0 ? -angle : angle);
            String number = Limits.number(limits.valueAt(input, end));
            ArcDrawing.scaleFont(number, 36).drawCentered(g, number, ArcDrawing.x(radius, at), ArcDrawing.y(radius, at),
                    input.color(ArcDrawing.LABEL));
        }
    }

    /** In the opening; it disappears when the shown number is zero. */
    private static void paintArrow(Graphics2D g, String shown, Color color, StyleInput input) {
        boolean moving = shown.matches(".*[1-9].*");
        if (moving) {
            boolean down = shown.startsWith("-");
            Drawing.pointer(g, RIGHT - 9, down ? 7 : -7, 14, down ? 180 : 0, color);
        } else {
            Drawing.line(g, new Line2D.Double(RIGHT - 16, 0, RIGHT - 4, 0), input.color(ArcDrawing.TRACK), 4);
        }
    }
}
