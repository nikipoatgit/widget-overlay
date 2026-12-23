package com.nikipo.ardupilotoverlay.overlay.style.cards;

import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Icon;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/** A card with the icon of the value in a round badge. A ring around the badge shows the level, if there is one. */
final class CardsBadgeStyle extends CardsTile {

    private static final String ID = "cardBadge";
    private static final FlagProperty RING =
            new FlagProperty(key(ID, "ring"), "Show level ring", true, Section.CONTENT);
    private static final NumberProperty BADGE_SIZE =
            new NumberProperty(key(ID, "badgeSize"), "Badge size", 76.0, 30, 160, 2, Section.DETAILS);
    private static final NumberProperty RING_WIDTH =
            new NumberProperty(key(ID, "ringWidth"), "Ring width", 6.0, 2, 20, 1, Section.DETAILS);
    private static final double GAP = 18;

    private final Icon icon;
    private final ColorProperty accent;
    /** Null if the value has no level. */
    private final CardsScale scale;

    CardsBadgeStyle(Subject subject, CardsTheme theme) {
        super(ID, "Icon card", subject.reading(), theme, 250, HEIGHT, 50);
        icon = subject.icon();
        accent = Drawing.accent(theme.accent());
        // A ring cannot show clearly whether a climb rate is above or below zero.
        scale = subject.kind().hasScale() && subject.kind() != Subject.Kind.CLIMB
                ? new CardsScale(subject, theme) : null;
    }

    @Override
    List<StyleProperty<?>> cardProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(List.of(BADGE_SIZE));
        if (scale == null) {
            all.add(accent);
        } else {
            all.addAll(scale.properties());
            all.addAll(List.of(RING, RING_WIDTH));
        }
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return property == RING_WIDTH || property.key().equals(Drawing.TRACK.key())
                ? input.get(RING) : super.contentApplies(property, input);
    }

    @Override
    List<String> fittingTexts(StyleInput input) {
        return scale == null ? super.fittingTexts(input) : scale.outerTexts(input);
    }

    @Override
    Rectangle2D textArea(StyleInput input, double width, double height) {
        double left = badge(input, width, height) + GAP;
        double inset = Math.max(0, (height - 72) / 2);
        return new Rectangle2D.Double(left, inset, width - left, height - 2 * inset);
    }

    @Override
    void paintGraphic(Graphics2D g, StyleInput input, double width, double height) {
        double size = badge(input, width, height);
        Color color = scale == null ? input.color(accent) : scale.color(input);
        Graphics2D badge = (Graphics2D) g.create();
        badge.translate(size / 2, height / 2);
        double disc = size / 2;
        if (scale != null && input.get(RING)) {
            double line = input.get(RING_WIDTH);
            double radius = disc - line / 2;
            Drawing.arc(badge, radius, 0, 360, line, BasicStroke.CAP_BUTT, scale.track(input));
            if (scale.end(input) > 0) {
                Drawing.arc(badge, radius, 0, 360 * scale.end(input), line, BasicStroke.CAP_ROUND, color);
            }
            disc -= line + 4;
        }
        badge.setColor(Drawing.faded(color, 0.16));
        badge.fill(new Ellipse2D.Double(-disc, -disc, 2 * disc, 2 * disc));
        double iconSize = disc * 1.25;
        icon.draw(badge, -iconSize / 2, -iconSize / 2, iconSize, color);
        badge.dispose();
    }

    private static double badge(StyleInput input, double width, double height) {
        return Math.min(input.get(BADGE_SIZE), Math.min(height, width / 2));
    }
}
