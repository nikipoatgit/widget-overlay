package com.nikipo.ardupilotoverlay.overlay.style.racing;

import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.style.TextLook;
import com.nikipo.ardupilotoverlay.overlay.style.TextStyle;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;

import java.awt.Graphics2D;
import java.awt.Shape;
import java.util.ArrayList;
import java.util.List;

/** Slanted label and value, optionally on a slanted plate. */
final class RacingTextStyle extends TextStyle {

    static final TextLook LOOK = TextLook.PLAIN.withFont("Condensed").withMark("Line").withSizes(62, 19)
            .withColors("#ffffffff", "#ffffffcc", RacingStyle.ORANGE).withPanel(RacingStyle.plate());

    RacingTextStyle(StyleCategory category, Subject subject, TextLook look) {
        super(category, "racingText", "Plate", subject, look);
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(super.contentProperties());
        all.add(RacingSlant.ANGLE);
        return all;
    }

    @Override
    protected Size contentSize(StyleInput input) {
        Size size = super.contentSize(input);
        return new Size(size.width() + RacingSlant.factor(input) * size.height(), size.height());
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        double height = super.contentSize(input).height();
        Graphics2D slanted = RacingSlant.slanted(g, input, 0, height);
        slanted.translate(0, -height);
        super.paintContent(slanted, input);
        slanted.dispose();
    }

    @Override
    protected Shape panelShape(StyleInput input, double width, double height) {
        return RacingSlant.panel(input, super.panelShape(input, width, height));
    }
}
