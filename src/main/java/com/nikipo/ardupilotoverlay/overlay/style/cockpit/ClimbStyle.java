package com.nikipo.ardupilotoverlay.overlay.style.cockpit;

import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Graphics2D;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

/** A vertical bar that grows up when climbing and down when sinking, beside the value. */
final class ClimbStyle extends CockpitStyle {

    private static final String ID = "climb";
    private static final NumberProperty RANGE = new NumberProperty("climb.range",
            "Range (±)", 10.0, 1, 1000, 1, Section.SCALE, "m/s");
    private static final ColorProperty UP = new ColorProperty("climb.up", "Climbing", "#6cc88cff", Section.COLORS);
    private static final ColorProperty DOWN = new ColorProperty("climb.down", "Sinking", "#f2b544ff", Section.COLORS);
    private static final ColorProperty TRACK = Drawing.track("#ffffff40");
    private static final NumberProperty HEIGHT =
            new NumberProperty(key(ID, "height"), "Height", 180.0, 120, 800, 10, Section.LAYOUT);
    private static final NumberProperty BAR =
            new NumberProperty(key(ID, "bar"), "Bar width", 16.0, 4, 40, 2, Section.LAYOUT);
    private static final NumberProperty VALUE_SIZE =
            new NumberProperty(key(ID, "valueSize"), "Value size", 44.0, 20, 60, 2, Section.TEXT);
    private static final NumberProperty DIVISIONS =
            new NumberProperty(key(ID, "divisions"), "Marks on each side", 4.0, 0, 10, 1, Section.SCALE);

    private static final double WIDTH = 184;

    ClimbStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Climb bar", PanelLook.box(GLASS, 8, 14), subject);
    }

    @Override
    List<StyleProperty<?>> instrumentProperties() {
        return List.of(RANGE, UP, DOWN, TRACK, HEIGHT, BAR, VALUE_SIZE, DIVISIONS);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(WIDTH, input.get(HEIGHT));
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        double half = input.get(HEIGHT) / 2;
        double bar = input.get(BAR);
        double x = WIDTH - bar;
        g.translate(0, half);
        g.setColor(input.color(TRACK));
        g.fill(new Rectangle2D.Double(x, -half, bar, 2 * half));
        double value = reading.value(input);
        double length = half * Drawing.fraction(Math.abs(value), 0, input.get(RANGE));
        g.setColor(input.color(value > 0 ? UP : DOWN));
        g.fill(new Rectangle2D.Double(x, value > 0 ? -length : 0, bar, length));

        int divisions = input.get(DIVISIONS).intValue();
        for (int i = 1; i <= divisions; i++) {
            double y = (half - 1) * i / divisions;
            double start = x - (i == divisions ? 14 : 9);
            Drawing.line(g, new Line2D.Double(start, y, x - 4, y), input.color(LABEL_COLOR), 2);
            Drawing.line(g, new Line2D.Double(start, -y, x - 4, -y), input.color(LABEL_COLOR), 2);
        }
        Drawing.line(g, new Line2D.Double(x - 16, 0, WIDTH - 1.5, 0), input.color(TEXT), 3);
        paintText(g, input, x - 26);
    }

    private void paintText(Graphics2D g, StyleInput input, double right) {
        Lettering font = valueLettering(input, input.get(VALUE_SIZE), right);
        double middle = font.capitalHeight() / 2;
        drawRight(g, font, reading.text(input), right, middle, input.color(TEXT));
        String label = label(input);
        drawRight(g, labelLettering(label, 20, right), label, right, -middle - 14, input.color(LABEL_COLOR));
        String unit = reading.unit(input);
        Lettering small = labelLettering(unit, 22, right);
        drawRight(g, small, unit, right, middle + 14 + small.capitalHeight(), input.color(LABEL_COLOR));
    }
}
