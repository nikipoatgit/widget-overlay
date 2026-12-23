package com.nikipo.ardupilotoverlay.overlay.style.classic;

import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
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

/** A heading indicator: the compass card turns around an aircraft that always points up. */
final class ClassicCardStyle extends ClassicCompassStyle {

    private static final String ID = "classicCard";
    private static final ColorProperty AIRCRAFT =
            new ColorProperty(key(ID, "aircraft"), "Aircraft and mark", ClassicInk.ORANGE, Section.COLORS);
    private static final NumberProperty AIRCRAFT_SIZE =
            new NumberProperty(key(ID, "aircraftSize"), "Aircraft size", 62.0, 20, 100, 2, Section.DETAILS);
    private static final double RADIUS = 112;
    private static final double MARK = 11;

    ClassicCardStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Heading card", subject, new ClassicRose(ID, "Degrees"), 36, false,
                PanelLook.disc(ClassicInk.FACE, 8));
    }

    @Override
    List<StyleProperty<?>> ownProperties() {
        return List.of(AIRCRAFT, AIRCRAFT_SIZE);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(2 * RADIUS, 2 * RADIUS);
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        g.translate(RADIUS, RADIUS);
        Color color = input.color(AIRCRAFT);
        if (!hasValue(input)) {
            color = Drawing.faded(color, 0.4);
        }
        rose.paint(g, input, RADIUS - MARK, reading.value(input));
        Drawing.pointer(g, 0, -RADIUS + MARK + 2, 13, 180, color);
        paintAircraft(g, -13, input.get(AIRCRAFT_SIZE), color);
        paintValue(g, input, 0, 39, 80);
    }

    /** Seen from above, around a point below the origin. */
    private static void paintAircraft(Graphics2D g, double y, double size, Color color) {
        double[][] outline = {{0, -0.5}, {0.055, -0.4}, {0.065, -0.14}, {0.52, 0.08}, {0.52, 0.17}, {0.065, 0.09},
                {0.045, 0.34}, {0.2, 0.43}, {0.2, 0.5}, {0, 0.46}};
        Path2D shape = new Path2D.Double();
        shape.moveTo(0, y - 0.5 * size);
        for (double[] point : outline) {
            shape.lineTo(point[0] * size, y + point[1] * size);
        }
        // Back to the nose along the other half.
        for (int i = outline.length - 1; i >= 0; i--) {
            shape.lineTo(-outline[i][0] * size, y + outline[i][1] * size);
        }
        shape.closePath();
        g.setColor(color);
        g.fill(shape);
    }
}
