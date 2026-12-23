package com.nikipo.ardupilotoverlay.overlay.style.cards;

import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ChoiceProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.Shape;
import java.awt.geom.Area;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/** A card that fills with colour as the value rises. */
final class CardsFillStyle extends CardsTile {

    private static final String ID = "cardFill";
    private static final ChoiceProperty DIRECTION = new ChoiceProperty(key(ID, "direction"), "Fills", "To the right",
            List.of("Upwards", "To the right"), Section.SCALE);
    private static final NumberProperty STRENGTH =
            new NumberProperty(key(ID, "strength"), "Fill opacity (%)", 45.0, 10, 100, 5, Section.COLORS);
    private static final NumberProperty EDGE =
            new NumberProperty(key(ID, "edge"), "Edge line width", 0.0, 0, 12, 1, Section.DETAILS);

    private static final float SOFT_END = 20;

    private final CardsScale scale;

    CardsFillStyle(Subject subject, CardsTheme theme) {
        super(ID, "Filling card", subject.number(), theme.withText(theme.text(), "#dce4ebff"), WIDTH, HEIGHT, 66);
        scale = new CardsScale(subject, theme);
    }

    @Override
    List<StyleProperty<?>> cardProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(scale.properties());
        // The card itself is the unfilled part.
        all.removeIf(property -> property.key().equals(Drawing.TRACK.key()));
        all.addAll(List.of(DIRECTION, STRENGTH, EDGE));
        return all;
    }

    @Override
    List<String> fittingTexts(StyleInput input) {
        return scale.outerTexts(input);
    }

    @Override
    void paintGraphic(Graphics2D g, StyleInput input, double width, double height) {
        double level = scale.end(input);
        if (scale.missing(input) || level == 0) {
            return;
        }
        Size whole = size(input);
        double inset = (whole.width() - width) / 2;
        Graphics2D tile = (Graphics2D) g.create();
        tile.translate(-inset, -inset);
        Shape outline = panelShape(input, whole.width(), whole.height());
        Color color = scale.color(input);
        tile.setPaint(softEnd(input, whole, level, Drawing.faded(color, input.get(STRENGTH) / 100)));
        tile.fill(outline);
        double edge = input.get(EDGE);
        if (edge > 0 && level < 1) {
            double length = input.get(DIRECTION).equals("Upwards") ? whole.height() : whole.width();
            tile.setColor(color);
            tile.fill(part(input, outline, whole, Math.max(0, level - edge / length), level));
        }
        tile.dispose();
    }

    /** The end is soft, because a hard edge behind the text looks like a mistake. */
    private static Paint softEnd(StyleInput input, Size size, double level, Color color) {
        if (level >= 1) {
            return color;
        }
        Color clear = Drawing.faded(color, 0);
        boolean upwards = input.get(DIRECTION).equals("Upwards");
        float end = (float) (upwards ? size.height() * (1 - level) : size.width() * level);
        return upwards ? new GradientPaint(0, end + SOFT_END, color, 0, end - SOFT_END, clear)
                : new GradientPaint(end - SOFT_END, 0, color, end + SOFT_END, 0, clear);
    }

    /** The piece of the card between two fractions. Cut out as a shape, because clipping leaves jagged edges. */
    private static Area part(StyleInput input, Shape outline, Size size, double from, double to) {
        Rectangle2D piece = input.get(DIRECTION).equals("Upwards")
                ? new Rectangle2D.Double(0, size.height() * (1 - to), size.width(), size.height() * (to - from))
                : new Rectangle2D.Double(size.width() * from, 0, size.width() * (to - from), size.height());
        Area area = new Area(outline);
        area.intersect(new Area(piece));
        return area;
    }
}
