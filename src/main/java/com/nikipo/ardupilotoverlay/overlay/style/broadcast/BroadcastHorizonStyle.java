package com.nikipo.ardupilotoverlay.overlay.style.broadcast;

import com.nikipo.ardupilotoverlay.overlay.style.AttitudeReading;
import com.nikipo.ardupilotoverlay.overlay.style.AttitudeStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ChoiceProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.util.List;

/** An open horizon of flat bars with solid wing blocks, and a tag below it with bank, pitch and a bank scale. */
final class BroadcastHorizonStyle extends AttitudeStyle {

    private static final String ID = "broadcastHorizon";
    private static final ColorProperty LINES =
            new ColorProperty(key(ID, "lines"), "Horizon and scale", "#ffffffff", Section.COLORS);
    private static final ColorProperty WINGS = Drawing.accent(Broadcast.BLUE);
    private static final ColorProperty TAG = new ColorProperty(key(ID, "tag"), "Tag", Broadcast.INK, Section.COLORS);
    private static final FlagProperty SHOW_TAG = new FlagProperty(key(ID, "showTag"), "Bank and pitch tag", true,
            Section.CONTENT);
    private static final NumberProperty WIDTH =
            new NumberProperty(key(ID, "width"), "Width", 620.0, 400, 1400, 20, Section.LAYOUT);
    private static final NumberProperty HORIZON_WIDTH =
            new NumberProperty(key(ID, "horizonWidth"), "Horizon line width", 7.0, 2, 24, 1, Section.DETAILS);
    private static final NumberProperty VALUE_SIZE = Broadcast.valueSize(ID, 40);
    private static final ChoiceProperty FONT = Broadcast.font(ID);

    private static final double VIEW_HEIGHT = 380;
    private static final double TAG_HEIGHT = 54;
    private static final double MIDDLE = VIEW_HEIGHT / 2;
    /** Half of the empty space in the middle. */
    private static final double GAP = 40;

    private static final double NAME_SIZE = 17;
    private static final double NAME_GAP = 9;

    BroadcastHorizonStyle() {
        super(Broadcast.CATEGORY, ID, "Open horizon", PanelLook.none());
    }

    @Override
    protected List<StyleProperty<?>> styleProperties() {
        return List.of(WIDTH, LINES, WINGS, SHOW_TAG, TAG, BroadcastAttitude.BANK_BAR, Drawing.TEXT,
                FONT, VALUE_SIZE, HORIZON_WIDTH);
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        if (property == BroadcastAttitude.BANK_BAR) {
            return input.get(ROLL_SCALE);
        }
        return input.get(SHOW_TAG) || property == TAG && input.get(ROLL_SCALE)
                || property != TAG && property != Drawing.TEXT && property != FONT && property != VALUE_SIZE;
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(Math.max(input.get(WIDTH), tagWidth(input)),
                VIEW_HEIGHT + tagHeight(input) + scaleHeight(input));
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        double half = contentSize(input).width() / 2;
        g.translate(half, MIDDLE);
        if (AttitudeReading.attitude(input) != null) {
            paintMoving(g, input, half);
        }
        BroadcastAttitude.paintWings(g, 240, 156, 14, input.color(WINGS));
        g.translate(0, MIDDLE);
        paintTag(g, input);
    }

    private void paintMoving(Graphics2D g, StyleInput input, double half) {
        Color color = input.color(LINES);
        double unitsPerDegree = 2 * MIDDLE / input.get(PITCH_RANGE);
        // Lines at the very ends would leave the widget when they tilt.
        paintPitchLines(g, input, unitsPerDegree, 100, GAP, MIDDLE - 80, 22, color);
        AffineTransform horizon = horizon(attitude(input), unitsPerDegree);
        Graphics2D sky = (Graphics2D) g.create();
        sky.transform(horizon);
        double thickness = input.get(HORIZON_WIDTH);
        for (int side : new int[]{-1, 1}) {
            double end = balanced(barEnd(horizon, side, half - 10), barEnd(horizon, -side, half - 10));
            if (end > GAP) {
                Broadcast.fill(sky, side > 0 ? GAP : -end, -thickness / 2, end - GAP, thickness, color);
            }
        }
        sky.dispose();
    }

    /** How far the horizon reaches on one side without leaving the view at the top or bottom. */
    private static double barEnd(AffineTransform horizon, int side, double longest) {
        double slope = side * horizon.getShearY();
        double start = horizon.getTranslateY();
        double room = MIDDLE - 12;
        if (Math.abs(start + slope * GAP) > room) {
            return 0;
        }
        return slope == 0 ? longest : Math.min(longest, (Math.signum(slope) * room - start) / slope);
    }

    private static void paintTag(Graphics2D g, StyleInput input) {
        Lettering font = numbers(input);
        double cell = tagWidth(input) / 2;
        double textHeight = tagHeight(input);
        Broadcast.fill(g, -cell, 0, 2 * cell, textHeight + scaleHeight(input), input.color(TAG));
        if (input.get(ROLL_SCALE)) {
            Graphics2D scale = (Graphics2D) g.create();
            scale.translate(0, textHeight);
            BroadcastAttitude.paintBankScale(scale, input, cell - 18, input.color(LINES));
            scale.dispose();
        }
        if (!input.get(SHOW_TAG)) {
            return;
        }
        Color color = input.color(Drawing.TEXT);
        Broadcast.fill(g, -1, 14, 2, textHeight - 28, Drawing.faded(color, 0.4));
        paintAngle(g, font, "BANK", BroadcastAttitude.bank(input), -cell / 2, textHeight, color);
        paintAngle(g, font, "PITCH", BroadcastAttitude.pitch(input), cell / 2, textHeight, color);
    }

    private static void paintAngle(Graphics2D g, Lettering font, String name, String angle, double x, double height,
                                   Color color) {
        Lettering label = Lettering.label(NAME_SIZE);
        double top = (height - label.capitalHeight() - NAME_GAP - font.capitalHeight()) / 2;
        label.drawCentered(g, name, x, top + label.capitalHeight() / 2, Drawing.faded(color, 0.8));
        font.drawCentered(g, angle, x, height - top - font.capitalHeight() / 2, color);
    }

    private static double tagHeight(StyleInput input) {
        return input.get(SHOW_TAG) ? Broadcast.height(TAG_HEIGHT, numbers(input).capitalHeight() + NAME_GAP
                + Lettering.label(NAME_SIZE).capitalHeight()) : 0;
    }

    private static double scaleHeight(StyleInput input) {
        return input.get(ROLL_SCALE) ? BroadcastAttitude.SCALE_HEIGHT + 4 : 0;
    }

    private static double tagWidth(StyleInput input) {
        return 2 * numbers(input).width("180° R") + 72;
    }

    private static Lettering numbers(StyleInput input) {
        return Lettering.of(input.get(FONT), input.get(VALUE_SIZE));
    }
}
