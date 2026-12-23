package com.nikipo.ardupilotoverlay.overlay.style.hud;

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
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.List;

/** A ring of dots with compass letters. It turns with the aircraft, or an arrow on it shows the wind. */
final class HudRoseStyle extends BaseStyle {

    private static final String ID = "hudRose";
    private static final NumberProperty DIAMETER =
            new NumberProperty(key(ID, "diameter"), "Diameter", 230.0, 140, 600, 10, Section.LAYOUT);
    private static final NumberProperty DOT_EVERY =
            new NumberProperty(key(ID, "dotEvery"), "Dot every (°)", 15.0, 5, 90, 5, Section.SCALE);
    private static final NumberProperty DOT_SIZE =
            new NumberProperty(key(ID, "dotSize"), "Dot size", 6.0, 2, 20, 1, Section.DETAILS);
    private static final NumberProperty LETTER_SIZE =
            new NumberProperty(key(ID, "letterSize"), "Direction size", 25.0, 14, 60, 2, Section.TEXT);
    private static final ColorProperty MARK = Drawing.accent(HudLook.WHITE);
    private static final double MARK_SIZE = 18;

    private final NumberReading reading;
    private final HudText text;
    private final boolean wind;

    HudRoseStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Dotted compass", PanelLook.none());
        this.reading = subject.number();
        this.wind = subject.kind() == Subject.Kind.WIND_DIRECTION;
        this.text = new HudText(ID, subject, HudLook.GREEN, 42, wind);
    }

    @Override
    protected boolean canFlip() {
        return false;
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = text.properties();
        all.addAll(List.of(DIAMETER, MARK, DOT_EVERY, DOT_SIZE, LETTER_SIZE));
        if (wind) {
            all.add(HudLook.lineWidth());
        }
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return text.applies(property, input);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(Math.max(input.get(DIAMETER), text.captionWidth(input)),
                input.get(DIAMETER) + text.captionHeight(input) + (wind ? 0 : MARK_SIZE + 4));
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        Size size = contentSize(input);
        text.paintCaption(g, input, 0, 0, size.width(), 0.5);
        double outer = input.get(DIAMETER) / 2;
        g.translate(size.width() / 2, size.height() - outer);

        double value = reading.value(input);
        boolean known = Double.isFinite(value);
        double radius = outer - input.get(LETTER_SIZE) / 2;
        paintRing(g, input, radius, known && !wind ? -value : 0, known);
        if (!wind) {
            Drawing.pointer(g, 0, -outer - 4, MARK_SIZE, 180, input.color(MARK));
        } else if (known) {
            paintWind(g, input, radius - input.get(LETTER_SIZE) * 0.7, value);
        }
        HudValue shown = text.fittingNumber(input, 0.8 * radius);
        shown.drawCentered(g, 0, 0, text.color(input), text.labelColor(input));
    }

    private void paintRing(Graphics2D g, StyleInput input, double radius, double turn, boolean known) {
        Color color = Drawing.faded(text.color(input), known ? 1 : 0.4);
        Lettering letters = Lettering.of(text.font(input), input.get(LETTER_SIZE));
        int step = input.get(DOT_EVERY).intValue();
        for (int degrees = 0; degrees < 360; degrees += 5) {
            double angle = Math.toRadians(degrees + turn);
            double x = Math.sin(angle) * radius;
            double y = -Math.cos(angle) * radius;
            // The letters stay upright, which is easier to read than turning them.
            if (degrees % 90 == 0) {
                letters.drawCentered(g, Compass.name(degrees), x, y, color);
            } else if (degrees % step == 0) {
                HudLook.dot(g, x, y, input.get(DOT_SIZE), color);
            }
        }
    }

    /** An arrow that blows across the ring, interrupted by the value. */
    private void paintWind(Graphics2D g, StyleInput input, double radius, double from) {
        Graphics2D arrow = (Graphics2D) g.create();
        arrow.rotate(Math.toRadians(from));
        Color color = input.color(MARK);
        double length = radius * 0.32;
        double lineWidth = input.get(HudLook.lineWidth()) + 1;
        HudLook.line(arrow, 0, -radius, 0, -radius + length, color, lineWidth);
        HudLook.line(arrow, 0, radius - length, 0, radius - 10, color, lineWidth);
        Drawing.pointer(arrow, 0, radius, MARK_SIZE, 180, color);
        arrow.dispose();
    }
}
