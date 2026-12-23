package com.nikipo.ardupilotoverlay.overlay.style.minimal;

import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.util.List;

/** One arrow between four compass points, beside the angle. North is always up. */
final class MinimalVaneStyle extends MinimalSymbolStyle {

    private static final String ID = "minimalVane";
    private static final ColorProperty POINTS = new ColorProperty(key(ID, "points"), "Compass points", "#ffffffff",
            Section.COLORS);
    private static final NumberProperty LINE_WIDTH = new NumberProperty(key(ID, "lineWidth"), "Arrow thickness", 5.0,
            1, 20, 1, Section.DETAILS);
    private static final NumberProperty HEAD = new NumberProperty(key(ID, "head"), "Arrow head size", 20.0, 6, 60, 2,
            Section.DETAILS);
    private static final NumberProperty DOT = new NumberProperty(key(ID, "dot"), "Point size", 6.0, 2, 30, 1,
            Section.DETAILS);

    private final FlagProperty reversed;

    MinimalVaneStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Arrow", subject, 120);
        // Wind is named after where it comes from, but an arrow shows where it goes.
        this.reversed = new FlagProperty(key(ID, "reversed"), "Reverse arrow",
                subject.kind() == Subject.Kind.WIND_DIRECTION, Section.CONTENT);
    }

    @Override
    List<StyleProperty<?>> symbolProperties() {
        return List.of(reversed, MinimalDrawing.ACCENT, POINTS, LINE_WIDTH, HEAD, DOT);
    }

    @Override
    double proportion() {
        return 1;
    }

    @Override
    void paintSymbol(Graphics2D symbol, StyleInput input, double width, double height) {
        Graphics2D g = Drawing.unflipped(symbol, 0, width);
        paintVane(g, input, width, height);
        g.dispose();
    }

    private void paintVane(Graphics2D g, StyleInput input, double width, double height) {
        g.translate(width / 2, height / 2);
        Lettering letter = Lettering.of(MinimalDrawing.FONT, height * 0.17);
        double radius = (height - letter.capitalHeight()) / 2;
        letter.drawCentered(g, "N", 0, -radius, input.color(POINTS));
        MinimalDrawing.dot(g, radius, 0, input.get(DOT), input.color(POINTS));
        MinimalDrawing.dot(g, 0, radius, input.get(DOT), input.color(POINTS));
        MinimalDrawing.dot(g, -radius, 0, input.get(DOT), input.color(POINTS));

        double angle = reading.value(input);
        if (!Double.isFinite(angle)) {
            return;
        }
        g.rotate(Math.toRadians(input.get(reversed) ? angle + 180 : angle));
        double length = radius * 0.68;
        double head = input.get(HEAD);
        Path2D arrow = new Path2D.Double();
        arrow.moveTo(0, length);
        arrow.lineTo(0, -length);
        arrow.moveTo(-head * 0.6, -length + head * 0.6);
        arrow.lineTo(0, -length);
        arrow.lineTo(head * 0.6, -length + head * 0.6);
        Drawing.line(g, arrow, input.color(MinimalDrawing.ACCENT), input.get(LINE_WIDTH));
    }
}
