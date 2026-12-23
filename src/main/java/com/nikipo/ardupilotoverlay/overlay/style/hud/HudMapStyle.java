package com.nikipo.ardupilotoverlay.overlay.style.hud;

import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.MapLook;
import com.nikipo.ardupilotoverlay.overlay.style.MapStyle;
import com.nikipo.ardupilotoverlay.overlay.widget.MapPosition;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

/** The path as a thin wire above a grid of small crosses, held by four corners or a ring of marks. */
final class HudMapStyle extends MapStyle {

    private static final NumberProperty CROSSES =
            new NumberProperty("hudMap.crosses", "Crosses in a row", 4.0, 0, 12, 1, Section.DETAILS);
    private static final double CORNER = 26;
    private static final double CROSS = 5;

    private final boolean round;

    HudMapStyle(StyleCategory category, String id, String name, MapLook look) {
        super(category, id, name, look);
        this.round = look.panel().round();
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(super.contentProperties());
        all.addAll(List.of(HudLook.COLOR, HudLook.lineWidth()));
        if (!round) {
            all.add(CROSSES);
        }
        return all;
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        Size size = contentSize(input);
        Color color = input.color(HudLook.COLOR);
        double lineWidth = input.get(HudLook.lineWidth());
        if (round) {
            paintRing(g, size, color, lineWidth);
        } else {
            HudLook.corners(g, 0, 0, size.width(), size.height(), CORNER, color, lineWidth);
            if (input.value() instanceof MapPosition) {
                paintCrosses(g, size, input.get(CROSSES).intValue(), Drawing.faded(color, 0.6));
            }
        }
        super.paintContent(g, input);
    }

    /** Marks for every ten degrees on the outer distance ring. */
    private static void paintRing(Graphics2D g, Size size, Color color, double lineWidth) {
        double radius = Math.min(size.width(), size.height()) / 2;
        Graphics2D ring = (Graphics2D) g.create();
        ring.translate(size.width() / 2, size.height() / 2);
        for (int degrees = 0; degrees < 360; degrees += 10) {
            Drawing.tick(ring, degrees, radius * (degrees % 90 == 0 ? 0.9 : 0.95), radius, lineWidth, color);
        }
        ring.dispose();
    }

    private static void paintCrosses(Graphics2D g, Size size, int count, Color color) {
        double distance = size.width() / (count + 1);
        int rows = (int) (size.height() / distance);
        double top = (size.height() - (rows - 1) * distance) / 2;
        for (int row = 0; row < rows; row++) {
            for (int column = 1; column <= count; column++) {
                double x = column * distance;
                double y = top + row * distance;
                HudLook.line(g, x - CROSS, y, x + CROSS, y, color, 2);
                HudLook.line(g, x, y - CROSS, x, y + CROSS, color, 2);
            }
        }
    }
}
