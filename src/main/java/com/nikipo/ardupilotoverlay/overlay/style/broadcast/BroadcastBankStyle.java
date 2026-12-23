package com.nikipo.ardupilotoverlay.overlay.style.broadcast;

import com.nikipo.ardupilotoverlay.overlay.style.AttitudeReading;
import com.nikipo.ardupilotoverlay.overlay.style.AttitudeStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ChoiceProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

/** A flat strip: bank on the left, pitch on the right, and between them a wide window on the horizon. */
final class BroadcastBankStyle extends AttitudeStyle {

    private static final String ID = "broadcastBank";
    private static final ColorProperty SKY = new ColorProperty(key(ID, "sky"), "Sky", "#5c93ffff", Section.COLORS);
    private static final ColorProperty GROUND =
            new ColorProperty(key(ID, "ground"), "Ground", "#5a4636ff", Section.COLORS);
    private static final ColorProperty LINES =
            new ColorProperty(key(ID, "lines"), "Lines", "#ffffffff", Section.COLORS);
    private static final ColorProperty HEADER = Drawing.accent(Broadcast.BLUE);
    private static final ColorProperty LABEL_COLOR = Drawing.labelColor("#ffffffff");
    private static final NumberProperty WINDOW =
            new NumberProperty(key(ID, "window"), "Horizon width", 320.0, 160, 1200, 20, Section.LAYOUT);
    private static final NumberProperty HEIGHT =
            new NumberProperty(key(ID, "height"), "Height", 150.0, 100, 600, 10, Section.LAYOUT);
    private static final NumberProperty VALUE_SIZE = Broadcast.valueSize(ID, 54);
    private static final NumberProperty LABEL_SIZE = Broadcast.labelSize(ID, 25);
    private static final ChoiceProperty FONT = Broadcast.font(ID);

    private static final double HEADER_HEIGHT = 38;
    private static final double SPACE = 16;

    BroadcastBankStyle() {
        super(Broadcast.CATEGORY, ID, "Bank strip", Broadcast.PANEL);
    }

    @Override
    protected List<StyleProperty<?>> styleProperties() {
        return List.of(WINDOW, HEIGHT, SKY, GROUND, LINES, HEADER, BroadcastAttitude.BANK_BAR, Drawing.TEXT,
                LABEL_COLOR,
                FONT, VALUE_SIZE, LABEL_SIZE);
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return property != BroadcastAttitude.BANK_BAR || input.get(ROLL_SCALE);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(2 * cellWidth(input) + input.get(WINDOW), height(input));
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        Size size = contentSize(input);
        double cell = cellWidth(input);
        paintCell(g, input, 0, "BANK", BroadcastAttitude.bank(input));
        paintCell(g, input, size.width() - cell, "PITCH", BroadcastAttitude.pitch(input));
        paintHorizon(g, input, cell);
    }

    private void paintCell(Graphics2D g, StyleInput input, double x, String label, String value) {
        double width = cellWidth(input);
        double middle = x + width / 2;
        double header = headerHeight(input);
        Broadcast.block(g, this, input, new Rectangle2D.Double(x, 0, width, header), input.color(HEADER));
        caption(input).drawCentered(g, label, middle, header / 2, input.color(LABEL_COLOR));
        numbers(input).drawCentered(g, value, middle, (header + height(input)) / 2,
                input.color(Drawing.TEXT));
    }

    private void paintHorizon(Graphics2D g, StyleInput input, double left) {
        double width = input.get(WINDOW);
        double height = height(input);
        boolean rollScale = input.get(ROLL_SCALE);
        double windowHeight = height - (rollScale ? BroadcastAttitude.SCALE_HEIGHT : 0);
        double unitsPerDegree = windowHeight / input.get(PITCH_RANGE);
        Color lines = input.color(LINES);
        boolean known = AttitudeReading.attitude(input) != null;

        Graphics2D window = (Graphics2D) g.create();
        window.clip(new Rectangle2D.Double(left, 0, width, windowHeight));
        if (known) {
            Broadcast.fill(window, left, 0, width, windowHeight, input.color(SKY));
            window.translate(left + width / 2, windowHeight / 2);
            AffineTransform horizon = horizon(attitude(input), unitsPerDegree);
            double far = 100 * width;
            window.setColor(input.color(GROUND));
            window.fill(horizon.createTransformedShape(new Rectangle2D.Double(-far, 0, 2 * far, far)));
            Drawing.line(window, horizon.createTransformedShape(new Line2D.Double(-far, 0, far, 0)), lines,
                    input.get(LINE_WIDTH));
            paintPitchLines(window, input, unitsPerDegree, 34, 0, windowHeight / 2 - 22, 18, lines);
        }
        window.dispose();

        Graphics2D fixed = (Graphics2D) g.create();
        fixed.translate(left + width / 2, windowHeight / 2);
        BroadcastAttitude.paintWings(fixed, width * 0.43, width * 0.28, input.get(LINE_WIDTH) * 3, lines);
        fixed.dispose();
        if (rollScale) {
            fixed = (Graphics2D) g.create();
            fixed.translate(left + width / 2, windowHeight);
            BroadcastAttitude.paintBankScale(fixed, input, width / 2 - SPACE, lines);
            fixed.dispose();
        }
    }

    private static double cellWidth(StyleInput input) {
        return Math.max(numbers(input).width("180° R"),
                caption(input).width("PITCH")) + 2 * SPACE;
    }

    private static Lettering numbers(StyleInput input) {
        return Lettering.of(input.get(FONT), input.get(VALUE_SIZE));
    }

    private static double height(StyleInput input) {
        return Broadcast.height(input.get(HEIGHT), headerHeight(input) + numbers(input).capitalHeight());
    }

    private static double headerHeight(StyleInput input) {
        return Broadcast.height(HEADER_HEIGHT, caption(input).capitalHeight());
    }

    private static Lettering caption(StyleInput input) {
        return Broadcast.caption(input.get(FONT), input.get(LABEL_SIZE));
    }
}
