package com.nikipo.ardupilotoverlay.overlay.style.cards;

import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/** A card with an upright bar that grows upwards from its middle when climbing and downwards when sinking. */
final class CardsClimbStyle extends CardsTile {

    private static final String ID = "cardClimb";
    private static final FlagProperty POINTER =
            new FlagProperty(key(ID, "pointer"), "Pointer", true, Section.DETAILS);
    private static final NumberProperty BAR_WIDTH =
            new NumberProperty(key(ID, "barWidth"), "Bar width", 16.0, 4, 60, 2, Section.DETAILS);
    private static final double POINTER_SIZE = 16;
    private static final double GAP = 8;

    private final CardsScale scale;
    private final ColorProperty down;

    CardsClimbStyle(Subject subject, CardsTheme theme) {
        super(ID, "Climb card", subject.number(), theme, WIDTH, HEIGHT, 56);
        scale = new CardsScale(subject, theme);
        down = new ColorProperty(key(ID, "down"), "Sinking", theme.second(), Section.COLORS);
    }

    @Override
    List<StyleProperty<?>> cardProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(scale.properties());
        all.addAll(List.of(down, BAR_WIDTH, POINTER));
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return super.contentApplies(property, input);
    }

    @Override
    List<String> fittingTexts(StyleInput input) {
        return scale.outerTexts(input);
    }

    @Override
    Rectangle2D textArea(StyleInput input, double width, double height) {
        double graphic = input.get(BAR_WIDTH) + GAP + (input.get(POINTER) ? POINTER_SIZE : 0);
        return new Rectangle2D.Double(0, 0, width - graphic, height);
    }

    @Override
    void paintGraphic(Graphics2D g, StyleInput input, double width, double height) {
        double bar = input.get(BAR_WIDTH);
        double x = width - bar;
        Color color = sinking(input) ? input.color(down) : scale.color(input);
        CardsBar.paint(g, new Rectangle2D.Double(x, 0, bar, height), scale.start(input), scale.end(input), 1,
                color, scale.track(input));
        double zero = height * (1 - scale.start(input));
        Drawing.line(g, new Line2D.Double(x - 3, zero, width, zero), input.color(text), 3);
        if (input.get(POINTER) && !scale.missing(input)) {
            Drawing.pointer(g, x - 4, height * (1 - scale.end(input)), POINTER_SIZE * 0.85, 90, input.color(text));
        }
    }

    private boolean sinking(StyleInput input) {
        return scale.end(input) < scale.start(input);
    }
}
