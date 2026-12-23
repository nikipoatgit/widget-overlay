package com.nikipo.ardupilotoverlay.overlay.style.broadcast;

import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.Limits;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/** A flat scale with a coloured flag that carries the number along it. Values around zero fill from the middle. */
final class BroadcastScaleStyle extends BroadcastStyle {

    private static final String ID = "broadcastScale";
    private static final NumberProperty WIDTH =
            new NumberProperty(key(ID, "width"), "Width", 420.0, 200, 1800, 20, Section.LAYOUT);
    private static final NumberProperty BAR =
            new NumberProperty(key(ID, "bar"), "Bar thickness", 14.0, 2, 60, 1, Section.DETAILS);
    private static final FlagProperty NUMBERS =
            new FlagProperty(key(ID, "numbers"), "Scale numbers", true, Section.SCALE);
    private static final NumberProperty DIVISIONS =
            new NumberProperty(key(ID, "divisions"), "Scale divisions", 4.0, 1, 20, 1, Section.SCALE);

    private static final double SPACE = 12;
    private static final double TIP = 9;
    private static final double GAP = 4;

    private final Limits limits;
    private final BroadcastFill fill;

    BroadcastScaleStyle(Subject subject) {
        super(ID, "Sliding flag", subject, PanelLook.box(Broadcast.INK, 0, 18), "#ffffffff", 36, 25);
        limits = new Limits(subject);
        fill = new BroadcastFill(subject);
    }

    @Override
    protected List<StyleProperty<?>> styleProperties() {
        List<StyleProperty<?>> all =
                new ArrayList<>(List.of(SHOW_LABEL, WIDTH, BAR, NUMBERS, DIVISIONS, Drawing.TRACK));
        all.addAll(limits.properties());
        all.addAll(fill.properties());
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        if (property == reading.label() || property == labelSize) {
            return input.get(SHOW_LABEL);
        }
        return property != labelColor || input.get(SHOW_LABEL) || input.get(NUMBERS);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(input.get(WIDTH), barTop(input) + input.get(BAR) + (input.get(NUMBERS) ? 26 : 0));
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        double width = input.get(WIDTH);
        if (input.get(SHOW_LABEL)) {
            Lettering caption = caption(input).fitting(label(input), width);
            caption.draw(g, label(input), 0, caption(input).capitalHeight(), input.color(labelColor));
        }
        double value = subject.number().value(input);
        double fraction = limits.fraction(input, value);
        double zero = subject.min() < 0 ? limits.fraction(input, 0) : 0;
        double top = barTop(input);
        double bar = input.get(BAR);
        Broadcast.fill(g, 0, top, width, bar, input.color(Drawing.TRACK));
        if (Double.isFinite(value)) {
            Broadcast.fill(g, width * Math.min(zero, fraction), top, width * Math.abs(fraction - zero), bar,
                    fill.color(input, fraction));
        }
        paintDivisions(g, input, top + bar);
        paintFlag(g, input, width * fraction, top - GAP, Double.isFinite(value));
    }

    private void paintDivisions(Graphics2D g, StyleInput input, double y) {
        if (!input.get(NUMBERS)) {
            return;
        }
        double width = input.get(WIDTH);
        Lettering font = Lettering.of(input.get(this.font), 21);
        int divisions = input.get(DIVISIONS).intValue();
        for (int i = 0; i <= divisions; i++) {
            String text = Limits.number(limits.valueAt(input, (double) i / divisions));
            // Below its place on the scale, but the outer numbers stay inside.
            double room = width - font.width(text);
            double x = Math.max(0, Math.min(room, width * i / divisions - font.width(text) / 2));
            font.draw(g, text, x, y + 26, input.color(labelColor));
        }
    }

    /** The tip is always at the value; the flag itself stops at the ends. Without a value it stays grey. */
    private void paintFlag(Graphics2D g, StyleInput input, double x, double bottom, boolean known) {
        BroadcastFigure figure = figure(input);
        double flagWidth = figure.width() + 2 * SPACE;
        double height = flagHeight(input);
        double width = input.get(WIDTH);
        double left = Math.max(0, Math.min(width - flagWidth, x - flagWidth / 2));
        Color color = input.color(known ? accent : Drawing.TRACK);
        Path2D flag = new Path2D.Double(new Rectangle2D.Double(left, bottom - TIP - height, flagWidth, height));
        if (known) {
            flag.moveTo(Math.max(left, x - TIP), bottom - TIP);
            flag.lineTo(x, bottom);
            flag.lineTo(Math.min(left + flagWidth, x + TIP), bottom - TIP);
            flag.closePath();
        }
        g.setColor(color);
        g.fill(flag);
        figure.draw(g, left, bottom - TIP - height / 2, flagWidth, 0.5,
                input.color(textColor()), input.color(textColor()));
    }

    private double flagHeight(StyleInput input) {
        return figure(input).font().capitalHeight() + 2 * SPACE - 4;
    }

    private double barTop(StyleInput input) {
        double label = input.get(SHOW_LABEL) ? caption(input).capitalHeight() + 14 : 0;
        return label + flagHeight(input) + TIP + GAP;
    }
}
