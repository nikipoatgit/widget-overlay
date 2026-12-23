package com.nikipo.ardupilotoverlay.overlay.style.cards;

import com.nikipo.ardupilotoverlay.overlay.style.AttitudeReading;
import com.nikipo.ardupilotoverlay.overlay.style.AttitudeStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.widget.Attitude;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

/** A card with a picture of the horizon and the angles of roll and pitch below it. */
final class CardsHorizonStyle extends AttitudeStyle {

    private static final String ID = "cardHorizon";
    private static final ColorProperty SKY = new ColorProperty(key(ID, "sky"), "Sky", "#4d87adff", Section.COLORS);
    private static final ColorProperty GROUND =
            new ColorProperty(key(ID, "ground"), "Ground", "#7d6850ff", Section.COLORS);
    private static final ColorProperty LINES =
            new ColorProperty(key(ID, "lines"), "Lines", "#ffffffff", Section.COLORS);
    private static final ColorProperty AIRCRAFT =
            new ColorProperty(key(ID, "aircraft"), "Aircraft", "#ffd27aff", Section.COLORS);
    private static final NumberProperty WIDTH =
            new NumberProperty(key(ID, "width"), "Picture width", 320.0, 200, 900, 10, Section.LAYOUT);
    private static final NumberProperty HEIGHT =
            new NumberProperty(key(ID, "height"), "Picture height", 230.0, 160, 700, 10, Section.LAYOUT);
    private static final NumberProperty PICTURE_CORNERS =
            new NumberProperty(key(ID, "pictureCorners"), "Picture corners", 10.0, 0, 60, 2, Section.DETAILS);

    private final CardsAngles angles;

    CardsHorizonStyle(CardsTheme theme) {
        super(StyleCategory.CARDS, ID, "Horizon card", PanelLook.box(theme.panel(), CardsTheme.CORNERS, 12));
        angles = new CardsAngles(ID, theme, 34);
    }

    @Override
    protected List<StyleProperty<?>> styleProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(angles.properties());
        all.addAll(List.of(SKY, GROUND, LINES, AIRCRAFT, WIDTH, HEIGHT, PICTURE_CORNERS));
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return angles.applies(property, input);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        double numbers = angles.height(input);
        return new Size(input.get(WIDTH), input.get(HEIGHT) + (numbers > 0 ? numbers + 28 : 0));
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        double width = input.get(WIDTH);
        double height = input.get(HEIGHT);
        double column = width / 2;
        double top = height + 17;
        angles.paint(g, input, "ROLL", Attitude::roll, 8, top, column - 20);
        angles.paint(g, input, "PITCH", Attitude::pitch, column + 8, top, column - 20);

        g.translate(width / 2, height / 2);
        double corner = 2 * input.get(PICTURE_CORNERS);
        Shape frame = new RoundRectangle2D.Double(-width / 2, -height / 2, width, height, corner, corner);
        if (AttitudeReading.attitude(input) == null) {
            // An empty picture, because a level horizon would look like a real one.
            g.setColor(Drawing.faded(input.color(SKY), 0.3));
            g.fill(frame);
            paintWings(g, input, Drawing.faded(input.color(AIRCRAFT), 0.4));
        } else {
            paintPicture(g, input, frame, width, height);
            paintWings(g, input, input.color(AIRCRAFT));
        }
    }

    private static void paintPicture(Graphics2D g, StyleInput input, Shape frame, double width, double height) {
        double unitsPerDegree = height / input.get(PITCH_RANGE);
        AffineTransform horizon = horizon(attitude(input), unitsPerDegree);
        double far = 100 * (width + height);
        // Cut out as a shape, because clipping leaves jagged edges.
        Area ground = new Area(horizon.createTransformedShape(new Rectangle2D.Double(-far, 0, 2 * far, far)));
        ground.intersect(new Area(frame));
        g.setColor(input.color(SKY));
        g.fill(frame);
        g.setColor(input.color(GROUND));
        g.fill(ground);

        Color lines = input.color(LINES);
        Graphics2D inside = (Graphics2D) g.create();
        inside.clip(frame);
        Drawing.line(inside, horizon.createTransformedShape(new Line2D.Double(-far, 0, far, 0)), lines,
                input.get(LINE_WIDTH));
        double radius = height / 2 - 10;
        paintPitchLines(inside, input, unitsPerDegree, 28, 0,
                input.get(ROLL_SCALE) ? radius - 48 : radius, 18, lines);
        inside.dispose();
        if (input.get(ROLL_SCALE)) {
            paintRollScale(g, input, radius, 60, lines, lines);
        }
    }

    /** Only the wing tips and the nose, so the pitch numbers stay readable. */
    private static void paintWings(Graphics2D g, StyleInput input, Color color) {
        double width = input.get(LINE_WIDTH) * 2;
        for (int side : new int[]{-1, 1}) {
            Drawing.line(g, new Line2D.Double(side * 72, 0, side * 108, 0), color, width);
        }
        g.setColor(color);
        g.fill(new Ellipse2D.Double(-width, -width, 2 * width, 2 * width));
    }
}
