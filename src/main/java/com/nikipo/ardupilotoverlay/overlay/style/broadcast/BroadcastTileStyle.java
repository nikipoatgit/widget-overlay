package com.nikipo.ardupilotoverlay.overlay.style.broadcast;

import com.nikipo.ardupilotoverlay.overlay.style.Limits;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

/** A score tile: a coloured header with the label above a large dark number on white, with the level along the bottom. */
final class BroadcastTileStyle extends BroadcastStyle {

    private static final String ID = "broadcastTile";
    private static final ColorProperty TEXT = new ColorProperty(key(ID, "text"), "Text", "#0e131bff", Section.COLORS);
    private static final ColorProperty UNFILLED =
            new ColorProperty(key(ID, "track"), "Unfilled part", "#0e131b38", Section.COLORS);
    private static final NumberProperty WIDTH =
            new NumberProperty(key(ID, "width"), "Least width", 190.0, 80, 800, 10, Section.LAYOUT);
    private static final NumberProperty HEADER =
            new NumberProperty(key(ID, "header"), "Header height", 38.0, 20, 120, 2, Section.LAYOUT);
    private static final FlagProperty SHOW_LEVEL =
            new FlagProperty(key(ID, "showLevel"), "Level line", true, Section.DETAILS);
    private static final NumberProperty LEVEL_HEIGHT =
            new NumberProperty(key(ID, "levelHeight"), "Level line width", 9.0, 2, 40, 1, Section.DETAILS);

    private static final double SPACE = 18;

    private final Limits limits;
    private final BroadcastFill fill;

    BroadcastTileStyle(Subject subject) {
        super(ID, "Score tile", subject, PanelLook.box("#f6f8fbf0", 0, 0), "#ffffffff", 66, 25);
        limits = new Limits(subject);
        fill = new BroadcastFill(subject);
    }

    /** Both sides look the same. */
    @Override
    protected boolean canFlip() {
        return false;
    }

    @Override
    ColorProperty textColor() {
        return TEXT;
    }

    @Override
    protected List<StyleProperty<?>> styleProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(List.of(WIDTH, HEADER));
        if (subject.kind().hasScale()) {
            all.addAll(limits.properties());
            all.addAll(fill.properties());
            all.addAll(List.of(UNFILLED, SHOW_LEVEL, LEVEL_HEIGHT));
        }
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        boolean ofLevel = property == LEVEL_HEIGHT || property == UNFILLED || fill.owns(property)
                || limits.properties().contains(property);
        return !ofLevel || input.get(SHOW_LEVEL);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        double text = Math.max(caption(input).width(label(input)), figure(input).width());
        return new Size(Math.max(input.get(WIDTH), text + 2 * SPACE),
                headerHeight(input) + valueHeight(input) + levelHeight(input));
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        double width = contentSize(input).width();
        double header = headerHeight(input);
        block(g, input, 0, 0, width, header, input.color(accent));
        caption(input).drawCentered(g, label(input), width / 2, header / 2, input.color(labelColor));
        figure(input).draw(g, 0, header + valueHeight(input) / 2, width, 0.5, input.color(TEXT), input.color(TEXT));

        double levelHeight = levelHeight(input);
        if (levelHeight > 0) {
            double top = header + valueHeight(input);
            double value = subject.number().value(input);
            double fraction = limits.fraction(input, value);
            // Values around zero grow from there.
            double zero = subject.min() < 0 ? limits.fraction(input, 0) : 0;
            block(g, input, 0, top, width, levelHeight, input.color(UNFILLED));
            if (Double.isFinite(value)) {
                block(g, input, width * Math.min(zero, fraction), top, width * Math.abs(fraction - zero), levelHeight,
                        fill.color(input, fraction));
            }
        }
    }

    private double valueHeight(StyleInput input) {
        return figure(input).font().capitalHeight() + 2 * SPACE;
    }

    private double levelHeight(StyleInput input) {
        return subject.kind().hasScale() && input.get(SHOW_LEVEL) ? input.get(LEVEL_HEIGHT) : 0;
    }

    private double headerHeight(StyleInput input) {
        return Broadcast.height(input.get(HEADER), caption(input).capitalHeight());
    }
}
