package com.nikipo.ardupilotoverlay.overlay.style.classic;

import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.util.List;

/** A flag with a notched end in a matte frame, below its label. */
final class ClassicFlagStyle extends ClassicStateStyle {

    private static final String ID = "classicFlag";
    private static final NumberProperty NOTCH =
            new NumberProperty(key(ID, "notch"), "Notch", 14.0, 0, 30, 2, Section.DETAILS);
    private static final NumberProperty MIN_WIDTH =
            new NumberProperty(key(ID, "width"), "Smallest width", 170.0, 60, 500, 10, Section.LAYOUT);
    private static final double GAP = 11;

    ClassicFlagStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Flag", subject, 40, PanelLook.box(ClassicInk.FACE, 12, 12));
    }

    @Override
    List<StyleProperty<?>> ownProperties() {
        return List.of(MIN_WIDTH, NOTCH);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        double textWidth = font(input).width(reading.text(input)) + 34 + input.get(NOTCH);
        double labelWidth = labelHeight(input) > 0 ? labelFont(input).width(input.get(reading.label())) : 0;
        return new Size(Math.max(input.get(MIN_WIDTH), Math.max(textWidth, labelWidth)),
                labelHeight(input) + flagHeight(input));
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        double width = contentSize(input).width();
        double top = labelHeight(input);
        if (top > 0) {
            labelFont(input).draw(g, input.get(reading.label()), 1, top - GAP, input.color(ClassicInk.DARK.label()));
        }
        double height = flagHeight(input);
        double notch = input.get(NOTCH);
        Path2D flag = new Path2D.Double();
        flag.moveTo(0, top);
        flag.lineTo(width, top);
        flag.lineTo(width - notch, top + height / 2);
        flag.lineTo(width, top + height);
        flag.lineTo(0, top + height);
        flag.closePath();
        paintFlag(g, input, flag);
        font(input).draw(g, reading.text(input), 14, top + (height + font(input).capitalHeight()) / 2,
                textColor(input));
    }

    private Lettering font(StyleInput input) {
        return Lettering.of(input.get(ClassicParts.FONT), input.get(valueSize));
    }

    private Lettering labelFont(StyleInput input) {
        return ClassicParts.captionFont(input, input.get(reading.label()), Double.MAX_VALUE);
    }

    private double flagHeight(StyleInput input) {
        return input.get(valueSize) * 1.25;
    }

    /** With the gap below it, or 0 without a label. */
    private double labelHeight(StyleInput input) {
        return input.get(ClassicParts.SHOW_LABEL) && !input.get(reading.label()).isEmpty()
                ? labelFont(input).capitalHeight() + GAP : 0;
    }
}
