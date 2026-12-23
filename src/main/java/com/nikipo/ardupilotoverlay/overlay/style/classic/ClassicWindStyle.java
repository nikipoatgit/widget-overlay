package com.nikipo.ardupilotoverlay.overlay.style.classic;

import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.util.List;

/** A wind dial with north at the top. The arrow flies in from where the wind comes. */
final class ClassicWindStyle extends ClassicCompassStyle {

    private static final String ID = "classicWind";
    private static final ColorProperty ARROW =
            new ColorProperty(key(ID, "arrow"), "Arrow", ClassicInk.ORANGE, Section.COLORS);
    private static final NumberProperty ARROW_WIDTH =
            new NumberProperty(key(ID, "arrowWidth"), "Arrow width", 26.0, 10, 50, 2, Section.DETAILS);
    private static final double RADIUS = 104;
    private static final double ARROW_LENGTH = 48;

    ClassicWindStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Wind dial", subject, new ClassicRose(ID, "None"), 40, true,
                PanelLook.disc(ClassicInk.FACE, 8));
    }

    @Override
    List<StyleProperty<?>> ownProperties() {
        return List.of(ARROW, ARROW_WIDTH);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(2 * RADIUS, 2 * RADIUS);
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        g.translate(RADIUS, RADIUS);
        rose.paintAround(g, input, RADIUS, reading.value(input));
        paintLabel(g, input, 0, -24, 78);
        paintValue(g, input, 0, 20, 78);
        if (hasValue(input)) {
            Graphics2D turned = (Graphics2D) g.create();
            turned.rotate(Math.toRadians(reading.value(input)));
            paintArrow(turned, input.get(ARROW_WIDTH), input.color(ARROW));
            turned.dispose();
        }
    }

    /** From the rim towards the middle, with a notch at its tail. */
    private static void paintArrow(Graphics2D g, double width, Color color) {
        double tail = -RADIUS;
        Path2D arrow = new Path2D.Double();
        arrow.moveTo(0, tail + ARROW_LENGTH);
        arrow.lineTo(-width / 2, tail);
        arrow.lineTo(0, tail + 10);
        arrow.lineTo(width / 2, tail);
        arrow.closePath();
        g.setColor(color);
        g.fill(arrow);
    }
}
