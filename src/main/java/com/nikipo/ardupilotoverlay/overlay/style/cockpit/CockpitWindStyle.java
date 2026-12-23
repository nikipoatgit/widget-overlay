package com.nikipo.ardupilotoverlay.overlay.style.cockpit;

import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Graphics2D;
import java.awt.geom.Line2D;
import java.util.List;

/** The wind block of a navigation display: an arrow blowing with the wind, and the direction beside it. */
final class CockpitWindStyle extends CockpitStyle {

    private static final String ID = "cockpitWind";
    private static final NumberProperty VALUE_SIZE =
            new NumberProperty(key(ID, "valueSize"), "Value size", 40.0, 20, 70, 2, Section.TEXT);
    private static final NumberProperty ARROW_SIZE =
            new NumberProperty(key(ID, "arrowSize"), "Arrow size", 92.0, 50, 200, 5, Section.LAYOUT);
    private static final NumberProperty ARROW_WIDTH =
            new NumberProperty(key(ID, "arrowWidth"), "Arrow width", 5.0, 2, 14, 1, Section.DETAILS);
    private static final FlagProperty NORTH =
            new FlagProperty(key(ID, "north"), "North mark", true, Section.DETAILS);
    private static final double GAP = 16;

    CockpitWindStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Wind arrow", PanelLook.box(GLASS, 8, 14), subject);
    }

    @Override
    List<StyleProperty<?>> instrumentProperties() {
        return List.of(ACCENT, ARROW_SIZE, ARROW_WIDTH, NORTH, VALUE_SIZE);
    }

    private double textWidth(StyleInput input) {
        String label = label(input);
        return Math.max(Lettering.label(20).width(label),
                lettering(input, input.get(VALUE_SIZE)).width("888°"));
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(input.get(ARROW_SIZE) + GAP + textWidth(input), input.get(ARROW_SIZE));
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        double size = input.get(ARROW_SIZE);
        double half = size / 2;
        double value = reading.value(input);
        Graphics2D dial = Drawing.unflipped(g, 0, size);
        dial.translate(half, half);
        // Marks at the main directions show that north is at the top.
        for (int degrees = 0; degrees < 360; degrees += 90) {
            if (degrees != 0 || !input.get(NORTH)) {
                Drawing.tick(dial, degrees, half, half - 7, 2, input.color(LABEL_COLOR));
            }
        }
        if (input.get(NORTH)) {
            lettering(input, 18).drawCentered(dial, "N", 0, -half + 7, input.color(LABEL_COLOR));
        }
        if (Double.isFinite(value)) {
            dial.rotate(Math.toRadians(value));
            double reach = half - 18;
            Drawing.line(dial, new Line2D.Double(0, -reach, 0, reach - 12), input.color(ACCENT),
                    input.get(ARROW_WIDTH));
            Drawing.pointer(dial, 0, reach + 5, 22, 180, input.color(ACCENT));
        }
        dial.dispose();

        String label = label(input);
        double x = size + GAP;
        Lettering font = valueLettering(input, input.get(VALUE_SIZE), textWidth(input) - input.get(VALUE_SIZE) * 0.4);
        double shift = label.isEmpty() ? 0 : 14;
        font.draw(g, reading.text(input) + reading.unit(input), x, half + shift + font.capitalHeight() / 2,
                input.color(TEXT));
        Lettering.label(20).draw(g, label, x, half - font.capitalHeight() / 2, input.color(LABEL_COLOR));
    }
}
