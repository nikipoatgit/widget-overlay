package com.nikipo.ardupilotoverlay.overlay.style.hud;

import com.nikipo.ardupilotoverlay.overlay.style.AttitudeReading;
import com.nikipo.ardupilotoverlay.overlay.style.AttitudeStyle;
import com.nikipo.ardupilotoverlay.overlay.style.BaseStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.Reading;
import com.nikipo.ardupilotoverlay.overlay.widget.Attitude;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.util.ArrayList;
import java.util.List;

/** A dashed horizon with a small cross in the middle and a pitch scale at both sides, as in video goggles. */
final class HudHorizonStyle extends BaseStyle {

    private static final String ID = "hudHorizon";
    private static final NumberProperty WIDTH =
            new NumberProperty(key(ID, "width"), "Width", 640.0, 240, 1800, 20, Section.LAYOUT);
    private static final NumberProperty HEIGHT =
            new NumberProperty(key(ID, "height"), "Height", 340.0, 120, 1000, 20, Section.LAYOUT);
    private static final NumberProperty DASHES =
            new NumberProperty(key(ID, "dashes"), "Dashes on each side", 4.0, 1, 12, 1, Section.DETAILS);
    private static final NumberProperty RANGE =
            new NumberProperty(key(ID, "range"), "Visible pitch (°)", 60.0, 20, 180, 10, Section.SCALE);
    private static final FlagProperty SCALE = new FlagProperty(key(ID, "scale"), "Pitch scale", true, Section.DETAILS);
    private static final FlagProperty CROSS =
            new FlagProperty(key(ID, "cross"), "Centre cross", true, Section.DETAILS);
    private static final ColorProperty COLOR = HudLook.color(HudLook.WHITE);
    private static final ColorProperty MARKS = Drawing.accent(HudLook.WHITE);

    private static final double GAP = 60;
    private static final double TICK = 16;

    HudHorizonStyle(StyleCategory category) {
        super(category, ID, "Goggles horizon", PanelLook.none());
    }

    @Override
    protected boolean canFlip() {
        return false;
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(List.of(WIDTH, HEIGHT, COLOR, MARKS, RANGE, SCALE, CROSS, DASHES,
                HudLook.lineWidth()));
        all.addAll(AttitudeReading.adjustments());
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return property != MARKS || input.get(SCALE) || input.get(CROSS);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(input.get(WIDTH), input.get(HEIGHT));
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        double halfWidth = input.get(WIDTH) / 2;
        double halfHeight = input.get(HEIGHT) / 2;
        double unitsPerDegree = 2 * halfHeight / input.get(RANGE);
        g.translate(halfWidth, halfHeight);
        Attitude attitude = AttitudeReading.attitude(input);
        Color color = Drawing.faded(input.color(COLOR), attitude == null ? 0.4 : 1);
        double lineWidth = input.get(HudLook.lineWidth());

        if (input.get(SCALE)) {
            paintScale(g, input, attitude, unitsPerDegree, color);
        }
        if (input.get(CROSS)) {
            Color mark = input.color(MARKS);
            Drawing.line(g, new Ellipse2D.Double(-7, -7, 14, 14), mark, lineWidth);
            HudLook.line(g, -24, 0, -7, 0, mark, lineWidth);
            HudLook.line(g, 7, 0, 24, 0, mark, lineWidth);
            HudLook.line(g, 0, -20, 0, -7, mark, lineWidth);
        }
        if (attitude == null) {
            Lettering.of(HudLook.FONT, 48).drawCentered(g, Reading.MISSING, 0, 50, input.color(COLOR));
            return;
        }
        // The horizon stays near the edge when it would leave the picture.
        double limit = 0.8 * halfHeight / unitsPerDegree;
        Attitude visible = new Attitude(attitude.roll(), Math.max(-limit, Math.min(limit, attitude.pitch())));
        Graphics2D sky = (Graphics2D) g.create();
        sky.transform(AttitudeStyle.horizon(visible, unitsPerDegree));
        double end = Math.max(GAP + 40, halfWidth - TICK - 50);
        double[] ends = HudLook.horizonEnds(visible, unitsPerDegree, halfWidth, halfHeight);
        double dashes = input.get(DASHES);
        double dash = (end - GAP) / (1.5 * dashes - 0.5);
        for (int side : new int[]{-1, 1}) {
            // Only whole dashes, so none is cut off.
            double room = side < 0 ? -ends[0] - GAP : ends[1] - GAP;
            int fitting = (int) Math.min(dashes, (room / dash + 0.5) / 1.5);
            HudLook.dashed(sky, side * GAP, side * (GAP + dash * (1.5 * fitting - 0.5)), 0, fitting, color,
                    lineWidth + 1);
        }
        sky.dispose();
    }

    /** Fixed marks for every ten degrees and a pointer at the present pitch. */
    private void paintScale(Graphics2D g, StyleInput input, Attitude attitude, double unitsPerDegree, Color color) {
        double halfWidth = input.get(WIDTH) / 2;
        double limit = input.get(RANGE) / 2;
        for (int side : new int[]{-1, 1}) {
            for (int pitch = -(int) limit / 10 * 10; pitch <= limit; pitch += 10) {
                HudLook.line(g, side * halfWidth, -pitch * unitsPerDegree,
                        side * (halfWidth - (pitch == 0 ? TICK : TICK * 0.5)), -pitch * unitsPerDegree, color,
                        input.get(HudLook.lineWidth()));
            }
            if (attitude != null) {
                double pitch = Math.max(-limit, Math.min(limit, attitude.pitch()));
                Drawing.pointer(g, side * (halfWidth - TICK - 5), -pitch * unitsPerDegree, 14, side * 90,
                        input.color(MARKS));
            }
        }
    }
}
