package com.nikipo.ardupilotoverlay.overlay.style.broadcast;

import com.nikipo.ardupilotoverlay.overlay.style.Compass;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ChoiceProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.util.List;

/** A solid block with a turning arrow, beside the angle and the name of the direction. */
final class BroadcastDirectionStyle extends BroadcastStyle {

    private static final String ID = "broadcastDirection";
    private static final ColorProperty ARROW =
            new ColorProperty(key(ID, "arrow"), "Arrow", "#ffffffff", Section.COLORS);
    private static final NumberProperty HEIGHT =
            new NumberProperty(key(ID, "height"), "Height", 104.0, 60, 400, 4, Section.LAYOUT);
    private static final NumberProperty ARROW_SIZE =
            new NumberProperty(key(ID, "arrowSize"), "Arrow size (%)", 60.0, 20, 90, 5, Section.DETAILS);
    private static final FlagProperty NAME =
            new FlagProperty(key(ID, "name"), "Direction name", true, Section.CONTENT);
    private static final FlagProperty NORTH = new FlagProperty(key(ID, "north"), "North mark", true, Section.DETAILS);

    private static final double SPACE = 20;
    private static final double ROW_GAP = 15;

    private final ChoiceProperty points;

    BroadcastDirectionStyle(Subject subject) {
        super(ID, "Arrow block", subject, Broadcast.PANEL, "#ffffffff", 50, 25);
        // The wind is named after where it comes from, but an arrow is read as where it blows to.
        points = new ChoiceProperty(key(ID, "points"), "Arrow points",
                subject.kind() == Subject.Kind.WIND_DIRECTION ? "Away from it" : "To the direction",
                List.of("To the direction", "Away from it"), Section.DETAILS);
    }

    @Override
    protected List<StyleProperty<?>> styleProperties() {
        return List.of(HEIGHT, NAME, ARROW, ARROW_SIZE, points, NORTH);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        double value = figure(input).width() + (input.get(NAME) ? nameRoom(input) : 0);
        return new Size(height(input) + 2 * SPACE + Math.max(value, caption(input).width(label(input))),
                height(input));
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        double height = height(input);
        double angle = subject.number().value(input);
        block(g, input, 0, 0, height, height, input.color(accent));
        if (input.get(NORTH)) {
            Broadcast.fill(g, height / 2 - 2, 5, 4, 9, input.color(ARROW));
        }
        if (Double.isFinite(angle)) {
            paintArrow(g, input, height, input.get(points).equals("Away from it") ? angle + 180 : angle);
        }

        double x = height + SPACE;
        BroadcastFigure figure = figure(input);
        Lettering caption = caption(input);
        double top = (height - textHeight(input)) / 2;
        double middle = top + caption.capitalHeight() + ROW_GAP + figure.font().capitalHeight() / 2;
        caption.draw(g, label(input), x, top + caption.capitalHeight(), input.color(labelColor));
        Graphics2D value = Drawing.unflipped(g, x, contentSize(input).width() - x - SPACE);
        figure.draw(value, x, middle, figure.width(), 0, input.color(textColor()), input.color(textColor()));
        if (input.get(NAME) && Double.isFinite(angle)) {
            String name = Compass.name((int) Math.round(angle / 45) * 45);
            Broadcast.text(value, figure.font(), name, x + figure.width() + SPACE, middle, input.color(labelColor));
        }
        value.dispose();
    }

    private static void paintArrow(Graphics2D g, StyleInput input, double block, double angle) {
        double half = block * input.get(ARROW_SIZE) / 200;
        Path2D arrow = new Path2D.Double();
        arrow.moveTo(0, -half);
        arrow.lineTo(half * 0.78, half);
        arrow.lineTo(0, half * 0.5);
        arrow.lineTo(-half * 0.78, half);
        arrow.closePath();
        AffineTransform turn = AffineTransform.getTranslateInstance(block / 2, block / 2);
        turn.rotate(Math.toRadians(angle));
        Graphics2D part = Drawing.unflipped(g, 0, block);
        part.setColor(input.color(ARROW));
        part.fill(turn.createTransformedShape(arrow));
        part.dispose();
    }

    private double nameRoom(StyleInput input) {
        return figure(input).font().width("NW") + SPACE;
    }

    private double height(StyleInput input) {
        return Broadcast.height(input.get(HEIGHT), textHeight(input));
    }

    private double textHeight(StyleInput input) {
        return caption(input).capitalHeight() + ROW_GAP + figure(input).font().capitalHeight();
    }
}
