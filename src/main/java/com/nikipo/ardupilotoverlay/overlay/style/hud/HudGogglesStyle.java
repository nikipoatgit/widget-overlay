package com.nikipo.ardupilotoverlay.overlay.style.hud;

import com.nikipo.ardupilotoverlay.overlay.style.BaseStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.LevelColors;
import com.nikipo.ardupilotoverlay.overlay.style.Limits;
import com.nikipo.ardupilotoverlay.overlay.style.NumberReading;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.StateColors;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.List;

/** White symbol and value on one line, as in video goggles. The symbols show the value as well. */
final class HudGogglesStyle extends BaseStyle {

    private static final String ID = "hudGoggles";
    private static final NumberProperty ICON_SIZE =
            new NumberProperty(key(ID, "iconSize"), "Symbol size", 44.0, 16, 160, 2, Section.LAYOUT);
    private static final FlagProperty SHOW_ICON =
            new FlagProperty(key(ID, "icon"), "Show symbol", true, Section.CONTENT);
    private static final ColorProperty ICON_COLOR = Drawing.accent(HudLook.WHITE);
    private static final LevelColors LEVELS = new LevelColors(HudLook.WHITE, "#ffc857ff", "#ff9a76ff");
    private static final StateColors STATES =
            new StateColors(HudLook.WHITE, HudLook.WHITE, "#7cffb2ff", "#ffc857ff", "#ff9a76ff");
    private static final double GAP = 14;

    private final Subject subject;
    private final HudText text;
    private final Limits limits;
    private final double align;

    HudGogglesStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Goggles", PanelLook.none());
        this.subject = subject;
        this.text = new HudText(ID, subject, HudLook.WHITE, subject.kind() == Subject.Kind.POSITION ? 32 : 44,
                false);
        this.limits = subject.kind().hasScale() ? new Limits(subject) : null;
        this.align = subject.right() ? 1 : 0;
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = text.properties();
        all.addAll(List.of(SHOW_ICON, ICON_SIZE));
        if (hasLevel()) {
            all.addAll(limits.properties());
            all.addAll(LEVELS.properties());
        } else if (subject.kind() == Subject.Kind.STATE) {
            all.addAll(STATES.properties());
        } else {
            all.add(ICON_COLOR);
        }
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        boolean ofIcon = property == ICON_SIZE || property == ICON_COLOR
                || limits != null && limits.properties().contains(property)
                || LEVELS.properties().contains(property) || STATES.properties().contains(property);
        return ofIcon ? input.get(SHOW_ICON) : text.applies(property, input);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(Math.max(rowWidth(input), text.captionWidth(input)), text.captionHeight(input)
                + rowHeight(input));
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        Size size = contentSize(input);
        text.paintCaption(g, input, 0, 0, size.width(), align);
        double middle = text.captionHeight(input) + rowHeight(input) / 2;
        HudValue shown = text.value(input);
        // Symbol and value stay together and line up with the edge of the video.
        double left = align * (size.width() - rowWidth(input) + shown.width() - shown.textWidth());
        if (input.get(SHOW_ICON)) {
            double iconSize = input.get(ICON_SIZE);
            paintIcon(g, input, left, middle - iconSize / 2, iconSize);
            left += iconSize + GAP;
        }
        shown.draw(g, left, middle, 0, text.color(input), text.labelColor(input));
    }

    private void paintIcon(Graphics2D g, StyleInput input, double x, double y, double size) {
        Graphics2D icon = Drawing.unflipped(g, x, size);
        icon.translate(x, y);
        double value = subject.reading() instanceof NumberReading number ? number.value(input) : Double.NaN;
        double fraction = limits == null ? 0 : limits.fraction(input, value);
        // A missing value is pale, not a warning.
        Color level = Double.isFinite(value) ? LEVELS.of(input, fraction) : Drawing.faded(text.color(input), 0.5);
        switch (subject.kind()) {
            case BATTERY -> HudIcons.battery(icon, size, fraction, level);
            case SIGNAL -> HudIcons.bars(icon, size, fraction, level);
            case HEADING -> HudIcons.arrow(icon, size, value, input.color(ICON_COLOR));
            // The arrow flies with the wind, away from where it comes from.
            case WIND_DIRECTION -> HudIcons.arrow(icon, size, value + 180, input.color(ICON_COLOR));
            case CLIMB -> HudIcons.climb(icon, size, value, input.color(ICON_COLOR));
            case STATE -> subject.icon().draw(icon, 0, 0, size,
                    STATES.of(input, subject.status().level(input)));
            default -> subject.icon().draw(icon, 0, 0, size, input.color(ICON_COLOR));
        }
        icon.dispose();
    }

    private boolean hasLevel() {
        return subject.kind() == Subject.Kind.BATTERY || subject.kind() == Subject.Kind.SIGNAL;
    }

    private double rowWidth(StyleInput input) {
        return (input.get(SHOW_ICON) ? input.get(ICON_SIZE) + GAP : 0) + text.value(input).width();
    }

    private double rowHeight(StyleInput input) {
        return Math.max(text.value(input).height(), input.get(SHOW_ICON) ? input.get(ICON_SIZE) : 0);
    }
}
