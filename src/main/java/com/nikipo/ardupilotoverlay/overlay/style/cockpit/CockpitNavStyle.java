package com.nikipo.ardupilotoverlay.overlay.style.cockpit;

import com.nikipo.ardupilotoverlay.overlay.style.Compass;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.MapLook;
import com.nikipo.ardupilotoverlay.overlay.style.MapStyle;
import com.nikipo.ardupilotoverlay.overlay.style.NumberReading;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.widget.MapPosition;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** A navigation display: the path and range rings around the aircraft, inside a compass card that turns. */
final class CockpitNavStyle extends MapStyle {

    private static final String ID = "cockpitNav";
    private static final ColorProperty CARD =
            new ColorProperty(key(ID, "card"), "Compass and rings", "#ffffffcc", Section.COLORS);
    private static final ColorProperty POINTER =
            new ColorProperty(key(ID, "pointer"), "Heading mark", "#6fd6ecff", Section.COLORS);
    private static final FlagProperty CARD_SHOWN =
            new FlagProperty(key(ID, "compass"), "Compass", true, Section.DETAILS);
    private static final NumberProperty RINGS =
            new NumberProperty(key(ID, "ringCount"), "Range rings", 2.0, 0, 5, 1, Section.DETAILS);

    /** The compass turns with the map, so these must stay as they are. */
    private static final Set<String> FIXED = Set.of(key(ID, "view"), key(ID, "up"), key(ID, "rings"),
            key(ID, "north"), key(ID, "scaleBar"), key(ID, "wholePath"));
    private static final double BAND = 40;

    private final List<StyleProperty<?>> settings = new ArrayList<>();

    CockpitNavStyle(StyleCategory category) {
        super(category, ID, "Navigation display", new MapLook(340, 340, PanelLook.disc(CockpitStyle.GLASS, 0),
                true, true, false, false, false, false, "#6fd6ecff", "#ffffffff", "#ffffff66", "B612"));
        super.contentProperties().stream().filter(property -> !FIXED.contains(property.key())
                && property != track).forEach(settings::add);
        settings.addAll(List.of(CARD, POINTER, CARD_SHOWN, RINGS));
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        return settings;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return property == font || property == POINTER ? input.get(CARD_SHOWN) : super.contentApplies(property, input);
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        if (input.value() instanceof MapPosition position) {
            Size size = contentSize(input);
            Graphics2D card = (Graphics2D) g.create();
            card.translate(size.width() / 2, size.height() / 2);
            double half = Math.min(size.width(), size.height()) / 2;
            paintRings(card, input, half);
            if (input.get(CARD_SHOWN)) {
                paintCard(card, input, half, position.heading());
            }
            card.dispose();
        }
        super.paintContent(g, input);
    }

    /** Range rings at round distances, as far out as they fit inside the compass. */
    private void paintRings(Graphics2D g, StyleInput input, double half) {
        double pixelsPerUnit = half / input.units().convert(input.get(RADIUS), "m");
        double farthest = (half - BAND) / pixelsPerUnit;
        double step = roundedDown(farthest / Math.max(1, input.get(RINGS)));
        Color color = input.color(CARD);
        for (int i = 1; i <= input.get(RINGS); i++) {
            double ring = i * step * pixelsPerUnit;
            Drawing.line(g, new Ellipse2D.Double(-ring, -ring, 2 * ring, 2 * ring), Drawing.faded(color, 0.45), 2);
            String text = NumberReading.format(i * step, step < 1 ? 1 : 0) + " "
                    + input.units().unitFor("m").strip();
            Lettering.label(17).drawCentered(g, text, 0, -ring + 14, color);
        }
    }

    /** The next lower number of 1, 2, 2.5 or 5 times a power of ten. */
    private static double roundedDown(double value) {
        double power = Math.pow(10, Math.floor(Math.log10(value)));
        double digit = value / power;
        return power * (digit >= 5 ? 5 : digit >= 2.5 && power >= 10 ? 2.5 : digit >= 2 ? 2 : 1);
    }

    private void paintCard(Graphics2D g, StyleInput input, double half, double heading) {
        Color color = input.color(CARD);
        for (int degrees = 0; degrees < 360; degrees += 10) {
            boolean main = degrees % 30 == 0;
            Drawing.tick(g, degrees - heading, half - 4, half - (main ? 14 : 9), main ? 3 : 2, color);
            if (main) {
                Graphics2D turned = (Graphics2D) g.create();
                turned.rotate(Math.toRadians(degrees - heading));
                String text = degrees % 90 == 0 ? Compass.name(degrees) : String.valueOf(degrees / 10);
                Lettering.of(input.get(font), degrees % 90 == 0 ? 20 : 17)
                        .drawCentered(turned, text, 0, -half + 26, color);
                turned.dispose();
            }
        }
        Drawing.pointer(g, 0, -half + 14, 14, 180, input.color(POINTER));
    }
}
