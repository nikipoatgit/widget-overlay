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
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ChoiceProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

/** Four quarter arcs with the main directions in the gaps, and a marker that points along the rim. */
final class ArcRoseStyle extends BaseStyle {

    private static final String ID = "arcRose";
    private static final ColorProperty NORTH =
            new ColorProperty(key(ID, "north"), "North", "#22d3eeff", Section.COLORS);
    private static final NumberProperty THICKNESS =
            new NumberProperty(key(ID, "thickness"), "Arc width", 7.0, 2, 24, 1, Section.DETAILS);
    private static final NumberProperty LETTERS =
            new NumberProperty(key(ID, "letters"), "Letter size", 24.0, 14, 34, 1, Section.TEXT);
    private static final FlagProperty MARKS =
            new FlagProperty(key(ID, "marks"), "Direction marks", true, Section.DETAILS);

    private static final double RADIUS = 96;
    private static final double MARKER = 20;
    private static final double CENTER = RADIUS + 14 + MARKER;

    private final NumberReading reading;
    private final ArcText text;
    private final boolean wind;
    private final ChoiceProperty top;

    ArcRoseStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Compass ring", PanelLook.none());
        this.reading = subject.number();
        this.text = new ArcText(ID, reading, 50);
        this.wind = subject.kind() == Subject.Kind.WIND_DIRECTION;
        this.top = new ChoiceProperty(key(ID, "top"), "Top of the ring", wind ? "North" : "Heading",
                wind ? List.of("North", "Wind") : List.of("North", "Heading"), Section.CONTENT);
    }

    @Override
    protected boolean canFlip() {
        return false;
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(text.properties());
        all.addAll(List.of(top, ArcDrawing.ACCENT, NORTH, ArcDrawing.TRACK, THICKNESS, LETTERS, MARKS));
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return text.applies(property, input, input.get(MARKS));
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(2 * CENTER, 2 * CENTER);
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        g.translate(CENTER, CENTER);
        double direction = reading.value(input);
        boolean known = Double.isFinite(direction);
        boolean northUp = input.get(top).equals("North");
        paintRing(g, input, known && !northUp ? -direction : 0);
        if (known) {
            paintMarker(g, northUp ? direction : 0, input.color(ArcDrawing.ACCENT));
        }
        boolean labelled = text.labelHeight(input) > 0;
        text.paintValue(g, input, 0, labelled ? -8 : 0, ArcText.MIDDLE, 130);
        text.paintLabel(g, input, 0, 32, ArcText.MIDDLE, 116);
    }

    private void paintRing(Graphics2D g, StyleInput input, double turn) {
        Lettering lettering = Lettering.of(ArcDrawing.FONT, input.get(LETTERS));
        double thickness = input.get(THICKNESS);
        double gap = Math.toDegrees(input.get(LETTERS) * 0.72 / RADIUS) + 2;
        for (int direction = 0; direction < 360; direction += 90) {
            double angle = direction + turn;
            ArcDrawing.track(g, input, RADIUS, angle + gap, 90 - 2 * gap, thickness);
            lettering.drawCentered(g, Compass.name(direction), ArcDrawing.x(RADIUS, angle),
                    ArcDrawing.y(RADIUS, angle), input.color(direction == 0 ? NORTH : ArcDrawing.TEXT));
            if (input.get(MARKS)) {
                for (int mark = 30; mark <= 60; mark += 30) {
                    double inner = RADIUS - thickness / 2 - 4;
                    Drawing.tick(g, angle + mark, inner, inner - 7, 2.5, input.color(ArcDrawing.LABEL));
                }
            }
        }
    }

    /** Points outwards to where the nose points, or inwards from where the wind comes. */
    private void paintMarker(Graphics2D g, double angle, Color color) {
        Graphics2D turned = (Graphics2D) g.create();
        turned.rotate(Math.toRadians(angle));
        double tip = wind ? -RADIUS - 14 : -CENTER + 1;
        Drawing.pointer(turned, 0, tip, wind ? MARKER - 1 : MARKER - 3, wind ? 180 : 0, color);
        turned.dispose();
    }
}
