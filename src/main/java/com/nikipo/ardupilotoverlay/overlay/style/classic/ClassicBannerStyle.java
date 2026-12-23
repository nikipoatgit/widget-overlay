package com.nikipo.ardupilotoverlay.overlay.style.classic;

import com.nikipo.ardupilotoverlay.overlay.style.Icon;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Graphics2D;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

/** A small round instrument with a coloured flag across its face. */
final class ClassicBannerStyle extends ClassicStateStyle {

    private static final String ID = "classicBanner";
    private static final NumberProperty BAND =
            new NumberProperty(key(ID, "band"), "Flag height", 48.0, 24, 90, 2, Section.DETAILS);
    private static final FlagProperty SHOW_ICON = new FlagProperty(key(ID, "icon"), "Show icon", true, Section.CONTENT);
    private static final ColorProperty ICON =
            new ColorProperty(key(ID, "iconColor"), "Icon", ClassicInk.WHITE, Section.COLORS);
    private static final double RADIUS = 78;
    private static final double ICON_SIZE = 30;

    private final Icon icon;

    ClassicBannerStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Round flag", subject, 36, PanelLook.disc(ClassicInk.FACE, 0));
        this.icon = subject.icon();
    }

    /** Both sides look the same. */
    @Override
    protected boolean canFlip() {
        return false;
    }

    @Override
    List<StyleProperty<?>> ownProperties() {
        return List.of(SHOW_ICON, ICON, BAND);
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return property == ICON ? input.get(SHOW_ICON) : super.contentApplies(property, input);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(2 * RADIUS, 2 * RADIUS);
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        g.translate(RADIUS, RADIUS);
        double half = input.get(BAND) / 2;
        Area flag = new Area(new Ellipse2D.Double(-RADIUS, -RADIUS, 2 * RADIUS, 2 * RADIUS));
        flag.intersect(new Area(new Rectangle2D.Double(-RADIUS, -half, 2 * RADIUS, 2 * half)));
        paintFlag(g, input, flag);
        String text = reading.text(input);
        ClassicParts.fitted(input, input.get(valueSize), text, 2 * RADIUS - 24)
                .drawCentered(g, text, 0, 0, textColor(input));
        double middle = (RADIUS + half) / 2;
        if (input.get(ClassicParts.SHOW_LABEL)) {
            ClassicParts.caption(g, input, input.get(reading.label()), 0, -middle + 4, 96,
                    input.color(ClassicInk.DARK.label()));
        }
        if (input.get(SHOW_ICON)) {
            icon.draw(g, -ICON_SIZE / 2, middle - 4 - ICON_SIZE / 2, ICON_SIZE, input.color(ICON));
        }
    }
}
