package com.nikipo.ardupilotoverlay.overlay.style.racing;

import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Icon;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.StateColors;
import com.nikipo.ardupilotoverlay.overlay.style.StatusReading;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/** A slanted plate with a block in the colour of the state, which holds the icon. */
final class RacingTagStyle extends RacingStyle {

    static final StateColors COLORS = new StateColors("#eef1f5ff", "#8fd3ffff", "#4ade80ff", "#ffc933ff", "#ff5148ff");

    private static final String ID = "racingTag";
    private static final ColorProperty ICON_COLOR =
            new ColorProperty(key(ID, "iconColor"), "Icon", "#14161bff", Section.COLORS);
    private static final FlagProperty SHOW_ICON = new FlagProperty(key(ID, "icon"), "Show icon", true, Section.CONTENT);
    private static final NumberProperty HEIGHT =
            new NumberProperty(key(ID, "height"), "Height", 70.0, 40, 160, 2, Section.LAYOUT);
    private static final NumberProperty TEXT_SIZE =
            new NumberProperty(key(ID, "textSize"), "Text size", 42.0, 16, 120, 2, Section.TEXT);

    private static final double THIN_BLOCK = 12;
    private static final double TEXT_GAP = 16;
    private static final double END = 20;
    private static final double LABEL_SPACE = 9;

    private final StatusReading reading;
    private final Icon icon;

    RacingTagStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Slanted tag", PanelLook.box(PLATE, 4, 0));
        this.reading = subject.status();
        this.icon = subject.icon();
    }

    @Override
    protected List<StyleProperty<?>> styleProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(reading.properties());
        all.addAll(COLORS.properties());
        all.addAll(
                List.of(SHOW_LABEL, SHOW_ICON, HEIGHT, Drawing.TEXT, LABEL_COLOR, ICON_COLOR, TEXT_SIZE, LABEL_SIZE));
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        if (property == ICON_COLOR) {
            return input.get(SHOW_ICON);
        }
        return property != reading.label() && property != LABEL_SIZE && property != LABEL_COLOR
                || input.get(SHOW_LABEL);
    }

    @Override
    Size uprightSize(StyleInput input) {
        double label = input.get(SHOW_LABEL)
                ? Lettering.label(input.get(LABEL_SIZE)).width(input.get(reading.label())) : 0;
        double text = Math.max(label, textFont(input).width(reading.text(input)));
        return new Size(blockWidth(input) + TEXT_GAP + text + END, input.get(HEIGHT));
    }

    @Override
    void paintUpright(Graphics2D g, StyleInput input) {
        double height = input.get(HEIGHT);
        double block = blockWidth(input);
        g.setColor(COLORS.of(input, reading.level(input)));
        g.fill(new Rectangle2D.Double(0, 0, block, height));
        if (input.get(SHOW_ICON)) {
            double size = height * 0.6;
            Graphics2D upright = RacingSlant.upright(g, input, block / 2, height / 2);
            icon.draw(upright, -size / 2, -size / 2, size, input.color(ICON_COLOR));
            upright.dispose();
        }

        Lettering font = textFont(input);
        double x = block + TEXT_GAP;
        double baseline = (height + font.capitalHeight()) / 2;
        if (input.get(SHOW_LABEL)) {
            Lettering labelFont = Lettering.label(input.get(LABEL_SIZE));
            double top = (height - labelFont.capitalHeight() - LABEL_SPACE - font.capitalHeight()) / 2;
            labelFont.draw(g, input.get(reading.label()), x, top + labelFont.capitalHeight(), input.color(LABEL_COLOR));
            baseline = height - top;
        }
        font.draw(g, reading.text(input), x, baseline, input.color(Drawing.TEXT));
    }

    private static Lettering textFont(StyleInput input) {
        return Lettering.of(input.get(FONT), input.get(TEXT_SIZE));
    }

    /** Without the icon the block is only a coloured edge. */
    private static double blockWidth(StyleInput input) {
        return input.get(SHOW_ICON) ? input.get(HEIGHT) * 0.94 : THIN_BLOCK;
    }
}
