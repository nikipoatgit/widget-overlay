package com.nikipo.ardupilotoverlay.overlay.style.cockpit;

import com.nikipo.ardupilotoverlay.overlay.style.Compass;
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
import java.awt.Shape;
import java.awt.geom.Line2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;

/** A horizontal strip of compass directions that slides past a fixed pointer. */
final class CompassTapeStyle extends CockpitStyle {

    private static final String ID = "compassTape";
    private static final NumberProperty WIDTH = new NumberProperty("compass.width",
            "Width", 640.0, 200, 1800, 20, Section.LAYOUT);
    private static final NumberProperty RANGE =
            new NumberProperty("compass.range", "Visible angle (°)", 120.0, 30, 360, 10, Section.SCALE);
    private static final ColorProperty BOX = new ColorProperty("compass.box", "Value box", "#05090fe6", Section.COLORS);
    private static final NumberProperty NUMBER_STEP =
            new NumberProperty(key(ID, "step"), "Number every (°)", 15.0, 5, 45, 5, Section.SCALE);
    private static final NumberProperty LETTER_SIZE =
            new NumberProperty(key(ID, "letterSize"), "Letter size", 28.0, 16, 34, 1, Section.TEXT);
    private static final NumberProperty VALUE_SIZE =
            new NumberProperty(key(ID, "valueSize"), "Value size", 34.0, 18, 40, 2, Section.TEXT);

    private static final double STRIP_HEIGHT = 62;
    private static final double POINTER = 13;
    private static final double BOX_WIDTH = 116;
    private static final double BOX_HEIGHT = 48;

    CompassTapeStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Compass strip", PanelLook.box(GLASS, 8, 0), subject);
    }

    @Override
    boolean hasLabel() {
        return false;
    }

    @Override
    protected boolean canFlip() {
        return false;
    }

    @Override
    List<StyleProperty<?>> instrumentProperties() {
        return List.of(WIDTH, RANGE, NUMBER_STEP, ACCENT, BOX, LETTER_SIZE, VALUE_SIZE);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(input.get(WIDTH), STRIP_HEIGHT + BOX_HEIGHT);
    }

    /** The value box hangs below the background. */
    @Override
    protected Shape panelShape(StyleInput input, double width, double height) {
        return super.panelShape(input, width, height - BOX_HEIGHT);
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        g.translate(input.get(WIDTH) / 2, 0);
        double value = reading.value(input);
        if (Double.isFinite(value)) {
            paintStrip(g, input, value);
        }
        double half = BOX_WIDTH / 2;
        double top = STRIP_HEIGHT;
        g.setColor(input.color(BOX));
        g.fill(new RoundRectangle2D.Double(-half, top, BOX_WIDTH, BOX_HEIGHT, 16, 16));
        Drawing.pointer(g, 0, top - POINTER, POINTER, 0, input.color(ACCENT));
        String text = reading.text(input) + reading.unit(input);
        valueLettering(input, input.get(VALUE_SIZE), BOX_WIDTH - 40)
                .drawCentered(g, text, 0, top + BOX_HEIGHT / 2, input.color(TEXT));
    }

    private void paintStrip(Graphics2D g, StyleInput input, double heading) {
        double half = input.get(WIDTH) / 2;
        double range = input.get(RANGE) / 2;
        double bottom = STRIP_HEIGHT - POINTER - 2;
        int step = Compass.step(input, NUMBER_STEP);
        for (int degrees = (int) Math.ceil((heading - range) / 5) * 5; degrees <= heading + range; degrees += 5) {
            double x = (degrees - heading) / range * half;
            boolean direction = degrees % 45 == 0;
            boolean numbered = degrees % step == 0 || direction;
            double strength = Math.min(1, Math.max(0, (half - 30 - Math.abs(x)) / (0.18 * half)));
            Color color = Drawing.faded(input.color(direction ? TEXT : LABEL_COLOR), strength);
            Drawing.line(g, new Line2D.Double(x, bottom - (numbered ? 11 : 6), x, bottom), color, numbered ? 3 : 2);
            if (numbered) {
                double size = input.get(LETTER_SIZE) * (direction ? 1 : 0.72);
                lettering(input, size).drawCentered(g, Compass.name(degrees), x, 20, color);
            }
        }
    }
}
