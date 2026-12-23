package com.nikipo.ardupilotoverlay.overlay.style.arc;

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
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;
import com.nikipo.ardupilotoverlay.telemetry.Route;

import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

/** The path inside an open arc that fills as the flight goes on, with the distance flown in the opening. */
final class ArcMapStyle extends MapStyle {

    private static final String ID = "arcMap";
    private static final NumberProperty THICKNESS =
            new NumberProperty(key(ID, "thickness"), "Progress arc width", 8.0, 2, 30, 1, Section.DETAILS);
    private static final NumberProperty SWEEP =
            new NumberProperty(key(ID, "sweep"), "Progress arc length (°)", 290.0, 180, 320, 10, Section.DETAILS);
    private static final FlagProperty DISTANCE =
            new FlagProperty(key(ID, "distance"), "Distance flown", true, Section.CONTENT);

    private static final double GAP = 4;

    ArcMapStyle(StyleCategory category) {
        super(category, ID, "Flight progress map", MapLook.wholeFlight(PanelLook.disc("#0f172a8c", 12).hidden())
                .withSize(300, 300).withColors("#22d3eeff", "#ffffffff").withFont(ArcDrawing.FONT));
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(super.contentProperties());
        all.addAll(List.of(ArcDrawing.TEXT, THICKNESS, SWEEP, ArcDrawing.SHADING, DISTANCE));
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return property == ArcDrawing.TEXT ? input.get(DISTANCE)
                : property == track || property.key().equals(ArcDrawing.ACCENT.key())
                        || super.contentApplies(property, input);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        Size map = super.contentSize(input);
        // The arc is a circle around the map, whatever the shape of the map is.
        double size = Math.max(map.width(), map.height()) + 2 * ring(input);
        return new Size(size, size);
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        Size map = super.contentSize(input);
        double size = contentSize(input).width();
        Graphics2D inside = (Graphics2D) g.create();
        inside.translate((size - map.width()) / 2, (size - map.height()) / 2);
        super.paintContent(inside, input);
        inside.dispose();

        g.translate(size / 2, size / 2);
        double thickness = input.get(THICKNESS);
        double sweep = input.get(SWEEP);
        double radius = (size - thickness) / 2;
        Drawing.arc(g, radius, -sweep / 2, sweep, thickness, BasicStroke.CAP_ROUND, input.color(track));
        if (input.value() instanceof MapPosition position) {
            double flown = length(position, true);
            double whole = length(position, false);
            ArcDrawing.fill(g, input, radius, -sweep / 2, sweep, thickness, 0,
                    Drawing.fraction(flown, 0, whole), input.color(ArcDrawing.ACCENT));
            if (input.get(DISTANCE)) {
                paintDistance(g, input, flown, radius);
            }
        }
    }

    private static void paintDistance(Graphics2D g, StyleInput input, double meters, double y) {
        String text = NumberReading.format(input.units().convert(meters, "m"), 0) + " "
                + input.units().unitFor("m").strip();
        Lettering font = Lettering.of(ArcDrawing.FONT, 26);
        font.draw(g, text, -font.width(text) / 2, y + 2, input.color(ArcDrawing.TEXT));
    }

    /** Length of the path in metres, up to the aircraft or to its end. */
    private static double length(MapPosition position, boolean flownOnly) {
        Route route = position.route();
        int points = flownOnly ? position.passed() : route.size();
        double length = 0;
        for (int i = 1; i < points; i++) {
            length += Math.hypot(route.x(i) - route.x(i - 1), route.y(i) - route.y(i - 1));
        }
        return flownOnly && points > 0
                ? length + Math.hypot(position.x() - route.x(points - 1), position.y() - route.y(points - 1)) : length;
    }

    private static double ring(StyleInput input) {
        return input.get(THICKNESS) + GAP;
    }
}
