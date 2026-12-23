package com.nikipo.ardupilotoverlay.overlay.style.cards;

import com.nikipo.ardupilotoverlay.overlay.style.Reading;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;

import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;

/** A wide card: the label at the top left, the value at the top right, and a scale over the whole width below. */
abstract class CardsWideTile extends CardsTile {

    private static final double GAP = 20;

    CardsWideTile(String id, String name, Reading reading, CardsTheme theme) {
        super(id, name, reading, theme, WIDE, HEIGHT, 50);
    }

    /** Height of the scale. */
    abstract double scaleHeight(StyleInput input);

    @Override
    final Rectangle2D textArea(StyleInput input, double width, double height) {
        return new Rectangle2D.Double(0, 0, width, Math.max(20, height - scaleHeight(input) - 14));
    }

    @Override
    final void paintText(Graphics2D g, StyleInput input, Rectangle2D area) {
        double half = (area.getWidth() - GAP) / 2;
        paintLabel(g, input, 0, 0, half);
        paintValue(g, input, area.getMaxX(), area.getMaxY(), half, area.getHeight(), true);
    }
}
