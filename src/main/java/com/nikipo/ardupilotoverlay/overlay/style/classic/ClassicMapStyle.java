package com.nikipo.ardupilotoverlay.overlay.style.classic;

import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.MapLook;
import com.nikipo.ardupilotoverlay.overlay.style.MapStyle;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.widget.MapPosition;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

/** A map in a round dial, with compass ticks on its rim. */
final class ClassicMapStyle extends MapStyle {

    private static final FlagProperty RIM = new FlagProperty("classic.rim", "Compass ticks", true, Section.SCALE);
    private static final ColorProperty RIM_COLOR =
            new ColorProperty("classic.rimColor", "Compass ticks", "#f5f2ebcc", Section.COLORS);

    private static final double NORTH_SIZE = 26;

    /** The same settings as in {@link MapStyle}, needed here to turn the ticks with the map. */

    ClassicMapStyle(StyleCategory category, String id, String name, MapLook look) {
        super(category, id, name, look.withColors(ClassicInk.ORANGE, ClassicInk.WHITE).withFont("Condensed"));
    }

    static PanelLook face() {
        return PanelLook.disc(ClassicInk.FACE, 8);
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(super.contentProperties());
        all.addAll(List.of(RIM, RIM_COLOR, ClassicRose.NORTH));
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        boolean ownNorth = input.get(RIM) && !input.get(rings);
        if (property == ClassicRose.NORTH) {
            return ownNorth;
        }
        if (property == RIM_COLOR) {
            return input.get(RIM);
        }
        return property == font && ownNorth || super.contentApplies(property, input);
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        if (input.get(RIM)) {
            paintRim(g, input);
        }
        super.paintContent(g, input);
    }

    private void paintRim(Graphics2D g, StyleInput input) {
        Size size = contentSize(input);
        Color color = input.color(RIM_COLOR);
        Graphics2D rim = (Graphics2D) g.create();
        rim.translate(size.width() / 2, size.height() / 2);
        double radius = Math.min(size.width(), size.height()) / 2;
        if (input.get(up).equals("Heading") && input.value() instanceof MapPosition position) {
            rim.rotate(Math.toRadians(-position.heading()));
        }
        for (int angle = 0; angle < 360; angle += 10) {
            boolean strong = angle % 30 == 0;
            Drawing.tick(rim, angle, radius, radius - (strong ? 14 : 8), strong ? 3 : 2,
                    Drawing.faded(color, strong ? 1 : 0.7));
        }
        // The distance rings bring their own north.
        if (!input.get(rings)) {
            Lettering.of(input.get(font), NORTH_SIZE).drawCentered(rim, "N", 0, -radius + 30,
                    input.color(ClassicRose.NORTH));
        }
        rim.dispose();
    }
}
