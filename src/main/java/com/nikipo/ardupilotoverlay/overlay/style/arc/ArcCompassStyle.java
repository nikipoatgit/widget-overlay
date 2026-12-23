package com.nikipo.ardupilotoverlay.overlay.style.arc;

import com.nikipo.ardupilotoverlay.overlay.style.BaseStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Compass;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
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

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

/** The top of a large compass card that turns under a fixed marker and fades out at both ends. */
final class ArcCompassStyle extends BaseStyle {

    private static final String ID = "arcCompass";
    private static final NumberProperty WIDTH =
            new NumberProperty(key(ID, "width"), "Width", 520.0, 240, 1200, 20, Section.LAYOUT);
    private static final NumberProperty BEND =
            new NumberProperty(key(ID, "bend"), "Bend of the arc (°)", 70.0, 20, 140, 10, Section.LAYOUT);
    private static final NumberProperty VISIBLE =
            new NumberProperty(key(ID, "visible"), "Visible directions (°)", 120.0, 40, 180, 10, Section.SCALE);
    private static final NumberProperty STEP =
            new NumberProperty(key(ID, "step"), "Mark every (°)", 15.0, 5, 45, 5, Section.SCALE);
    private static final NumberProperty THICKNESS =
            new NumberProperty(key(ID, "thickness"), "Line width", 4.0, 1, 20, 1, Section.DETAILS);
    private static final FlagProperty NUMBERS =
            new FlagProperty(key(ID, "numbers"), "Numbers", true, Section.SCALE);
    private static final ColorProperty NORTH =
            new ColorProperty(key(ID, "north"), "North", "#22d3eeff", Section.COLORS);

    private static final double MARKER = 16;

    private final NumberReading reading;
    private final ArcText text;

    ArcCompassStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Compass arc", PanelLook.none());
        this.reading = subject.number();
        this.text = new ArcText(ID, reading, 58);
    }

    @Override
    protected boolean canFlip() {
        return false;
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(text.properties());
        all.addAll(List.of(ArcDrawing.ACCENT, NORTH, ArcDrawing.TRACK, WIDTH, BEND, VISIBLE, STEP, NUMBERS,
                THICKNESS));
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return text.applies(property, input, true);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(input.get(WIDTH), Math.max(textTop(input) + text.valueHeight(input)
                + (text.labelHeight(input) > 0 ? 16 + text.labelHeight(input) : 0), depth(input) + 60));
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        double middle = input.get(WIDTH) / 2;
        double valueHeight = text.valueHeight(input);
        double top = textTop(input);
        text.paintValue(g, input, middle, top + valueHeight / 2, ArcText.MIDDLE, input.get(WIDTH));
        text.paintLabel(g, input, middle, top + valueHeight + 16 + text.labelHeight(input) / 2, ArcText.MIDDLE,
                input.get(WIDTH));

        Drawing.pointer(g, middle, MARKER, MARKER, 180, input.color(ArcDrawing.ACCENT));
        g.translate(middle, MARKER + 6 + radius(input));
        paintLine(g, input);
        double heading = reading.value(input);
        if (Double.isFinite(heading)) {
            paintCard(g, input, heading);
        }
    }

    /** The line of the card, in parts that get fainter towards the ends. */
    private static void paintLine(Graphics2D g, StyleInput input) {
        double bend = input.get(BEND);
        int parts = 60;
        for (int i = 0; i < parts; i++) {
            double angle = bend * ((i + 0.5) / parts - 0.5);
            Drawing.arc(g, radius(input), angle - bend / parts / 2, bend / parts, input.get(THICKNESS),
                    BasicStroke.CAP_BUTT, Drawing.faded(input.color(ArcDrawing.TRACK), visibility(input, angle)));
        }
    }

    private void paintCard(Graphics2D g, StyleInput input, double heading) {
        double bendPerDegree = input.get(BEND) / input.get(VISIBLE);
        double inner = radius(input) - input.get(THICKNESS) / 2 - 5;
        int step = Compass.step(input, STEP);
        int first = (int) Math.ceil((heading - input.get(VISIBLE) / 2) / step) * step;
        for (int direction = first; direction <= heading + input.get(VISIBLE) / 2; direction += step) {
            double angle = (direction - heading) * bendPerDegree;
            double visibility = visibility(input, angle);
            boolean main = Math.floorMod(direction, 45) == 0;
            boolean named = main || direction % 30 == 0 && input.get(NUMBERS);
            Color color = input.color(Math.floorMod(direction, 360) == 0 ? NORTH
                    : main ? ArcDrawing.TEXT : ArcDrawing.LABEL);
            Drawing.tick(g, angle, inner, inner - (named ? 12 : 7), named ? 3 : 2.5, Drawing.faded(color, visibility));
            if (named) {
                Graphics2D turned = (Graphics2D) g.create();
                turned.rotate(Math.toRadians(angle));
                Lettering.of(ArcDrawing.FONT, main ? 26 : ArcDrawing.SCALE_TEXT).drawCentered(turned,
                        Compass.name(direction), 0, -inner + 30, Drawing.faded(color, visibility));
                turned.dispose();
            }
        }
    }

    /** 1 in the middle, falling to 0 at the ends of the arc. */
    private static double visibility(StyleInput input, double angle) {
        double distance = Math.abs(angle) / (input.get(BEND) / 2);
        return Math.max(0, Math.min(1, (1 - distance) / 0.35));
    }

    private static double radius(StyleInput input) {
        return input.get(WIDTH) / 2 / Math.sin(Math.toRadians(input.get(BEND) / 2));
    }

    private static double depth(StyleInput input) {
        return radius(input) * (1 - Math.cos(Math.toRadians(input.get(BEND) / 2)));
    }

    private static double textTop(StyleInput input) {
        return MARKER + 6 + input.get(THICKNESS) + 72;
    }
}
