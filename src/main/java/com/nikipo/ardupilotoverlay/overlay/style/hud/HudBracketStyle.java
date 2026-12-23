package com.nikipo.ardupilotoverlay.overlay.style.hud;

import com.nikipo.ardupilotoverlay.overlay.style.BaseStyle;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ChoiceProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Graphics2D;
import java.util.List;

/** A value in a box that is open at the top and bottom, with a tip that points into the picture. */
final class HudBracketStyle extends BaseStyle {

    private static final String ID = "hudBracket";
    private static final NumberProperty OPENING =
            new NumberProperty(key(ID, "opening"), "Opening (%)", 80.0, 0, 100, 5, Section.DETAILS);
    private static final NumberProperty SPACE =
            new NumberProperty(key(ID, "space"), "Space around value", 18.0, 4, 80, 2, Section.LAYOUT);
    /** Room for the tip, on both sides so that the value stays in the middle. */
    private static final double TIP = 11;

    private final HudText text;
    private final ChoiceProperty tip;
    private final double align;

    HudBracketStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Open bracket", PanelLook.none());
        boolean hasSide = subject.kind().hasScale() || subject.kind() == Subject.Kind.NUMBER;
        this.text = new HudText(ID, subject, HudLook.GREEN, hasSide ? 46 : 36, true);
        this.tip = new ChoiceProperty(key(ID, "tip"), "Pointing tip",
                !hasSide ? "None" : subject.right() ? "Left" : "Right",
                List.of("None", "Left", "Right"), Section.DETAILS);
        this.align = subject.right() ? 1 : 0;
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = text.properties();
        all.addAll(List.of(SPACE, HudLook.lineWidth(), OPENING, tip));
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return text.applies(property, input);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(Math.max(boxWidth(input), text.captionWidth(input) + 2 * TIP),
                text.captionHeight(input) + boxHeight(input));
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        double width = contentSize(input).width();
        double boxWidth = boxWidth(input);
        double boxHeight = boxHeight(input);
        double left = align * (width - boxWidth) + TIP;
        double top = text.captionHeight(input);
        double frame = boxWidth - 2 * TIP;
        int notch = switch (input.get(tip)) {
            case "Left" -> -1;
            case "Right" -> 1;
            default -> 0;
        };
        text.paintCaption(g, input, TIP, 0, width - 2 * TIP, align);
        HudLook.bracket(g, left, top, frame, boxHeight, frame / 2 * (1 - input.get(OPENING) / 100), notch,
                text.color(input), input.get(HudLook.lineWidth()));
        text.value(input).drawCentered(g, left + frame / 2, top + boxHeight / 2, text.color(input),
                text.labelColor(input));
    }

    private double boxWidth(StyleInput input) {
        return text.value(input).balancedWidth() + 2 * input.get(SPACE) + 2 * TIP;
    }

    private double boxHeight(StyleInput input) {
        return text.value(input).height() + 1.7 * input.get(SPACE);
    }
}
