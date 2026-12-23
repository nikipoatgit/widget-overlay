package com.nikipo.ardupilotoverlay.overlay.style.hud;

import com.nikipo.ardupilotoverlay.overlay.style.BaseStyle;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.StatusReading;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ChoiceProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.List;

/** A word between four corner marks, in the colour of the state. */
final class HudStateStyle extends BaseStyle {

    private static final String ID = "hudState";
    private static final NumberProperty CORNER =
            new NumberProperty(key(ID, "corner"), "Corner length", 14.0, 4, 60, 2, Section.DETAILS);
    private static final NumberProperty SPACE =
            new NumberProperty(key(ID, "space"), "Space around text", 20.0, 6, 80, 2, Section.LAYOUT);
    private static final ChoiceProperty COLORED =
            new ChoiceProperty(key(ID, "colored"), "Colour by state", "Text and corners",
                    List.of("Text and corners", "Text", "Corners"), Section.COLORS);
    /** Short words get the same frame, so it rarely changes its size. */
    private static final String SHORTEST = "MANUAL";

    private final StatusReading reading;
    private final HudText text;

    HudStateStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Corner marks", PanelLook.none());
        this.reading = subject.status();
        this.text = new HudText(ID, subject, HudLook.GREEN, 36, false);
    }

    /** Both sides look the same. */
    @Override
    protected boolean canFlip() {
        return false;
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = text.properties();
        all.addAll(HudLook.STATES.properties());
        all.addAll(List.of(COLORED, SPACE, CORNER, HudLook.lineWidth()));
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return property.key().equals(HudLook.COLOR.key()) ? !input.get(COLORED).equals("Text and corners")
                : text.applies(property, input);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        HudValue word = text.value(input);
        double wordWidth = Math.max(word.width(), word.font().width(SHORTEST));
        return new Size(Math.max(wordWidth, text.captionWidth(input)) + 2 * input.get(SPACE),
                text.captionHeight(input) + word.height() + 1.7 * input.get(SPACE));
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        Size size = contentSize(input);
        Color state = HudLook.STATES.of(input, reading.level(input));
        Color corners = input.get(COLORED).equals("Text") ? text.color(input) : state;
        Color word = input.get(COLORED).equals("Corners") ? text.color(input) : state;
        double top = 0.85 * input.get(SPACE);
        HudLook.corners(g, 0, 0, size.width(), size.height(), input.get(CORNER), corners,
                input.get(HudLook.lineWidth()));
        text.paintCaption(g, input, 0, top, size.width(), 0.5);
        text.value(input).drawCentered(g, size.width() / 2, size.height() - top - text.value(input).height() / 2,
                word, word);
    }
}
