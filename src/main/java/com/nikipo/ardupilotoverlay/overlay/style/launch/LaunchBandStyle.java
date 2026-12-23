package com.nikipo.ardupilotoverlay.overlay.style.launch;

import com.nikipo.ardupilotoverlay.overlay.style.BaseStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Icon;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.Reading;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ChoiceProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

/** A band that starts round a small ring with an icon and carries the label and value beside it. */
final class LaunchBandStyle extends BaseStyle {

    private static final String ID = "launchBand";
    private static final NumberProperty RING_WIDTH =
            new NumberProperty(key(ID, "ringWidth"), "Ring width", 6.0, 2, 20, 1, Section.DETAILS);
    private static final NumberProperty RING_SIZE =
            new NumberProperty(key(ID, "ringSize"), "Ring size", 88.0, 50, 200, 4, Section.LAYOUT);
    private static final NumberProperty ICON_SIZE =
            new NumberProperty(key(ID, "iconSize"), "Icon size", 40.0, 0, 120, 2, Section.DETAILS);
    private static final ColorProperty ICON =
            new ColorProperty(key(ID, "iconColor"), "Icon", LaunchText.WHITE, Section.COLORS);

    private static final double GAP = 20;
    private static final double END = 16;
    private static final double ROW_GAP = 15;
    private static final double SWEEP = 260;

    private final Reading reading;
    private final Icon icon;
    /** Null for values without limits; their ring is only a frame. */
    private final LaunchScale scale;
    private final LaunchText text = new LaunchText(ID, 48, 20);
    private final NumberProperty width;
    private final ChoiceProperty side;

    LaunchBandStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Launch band", PanelLook.box(LaunchText.PLATE, 6, 10));
        this.reading = subject.reading();
        this.icon = subject.icon();
        this.scale = subject.kind().hasScale() ? new LaunchScale(subject) : null;
        this.width = new NumberProperty(key(ID, "width"), "Width",
                subject.kind() == Subject.Kind.POSITION ? 560.0 : 300.0, 150, 1200, 10, Section.LAYOUT);
        this.side = new ChoiceProperty(key(ID, "side"), "Ring side", subject.right() ? "Right" : "Left",
                List.of("Left", "Right"), Section.LAYOUT);
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(reading.properties());
        all.addAll(text.properties());
        all.addAll(scale == null ? List.of(Drawing.TRACK) : scale.properties());
        all.addAll(List.of(width, side, RING_SIZE, RING_WIDTH, ICON_SIZE, ICON));
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return text.applies(property, input, reading, false) && (property != ICON || input.get(ICON_SIZE) > 0);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(input.get(width), input.get(RING_SIZE));
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        double size = input.get(RING_SIZE);
        boolean right = onRight(input);
        double center = right ? input.get(width) - size / 2 : size / 2;
        paintRing(g, input, center, size);

        double labelHeight = text.label(input, reading).isEmpty() ? 0
                : text.labelFont(input).capitalHeight() + ROW_GAP;
        double valueHeight = text.valueFont(input).capitalHeight();
        double top = (size - labelHeight - valueHeight) / 2;
        double x = right ? center - size / 2 - GAP : center + size / 2 + GAP;
        double anchor = right ? LaunchText.RIGHT : LaunchText.LEFT;
        double room = Math.max(1, input.get(width) - size - GAP - END);
        LaunchText.draw(g, LaunchText.fit(text.labelFont(input), room, text.label(input, reading)),
                text.label(input, reading), x, top + text.labelFont(input).capitalHeight(), anchor,
                text.labelColor(input));
        text.paintValue(g, input, reading.text(input), reading.unit(input),
                scale == null ? "" : scale.widest(input), x, top + labelHeight + valueHeight, anchor, room);
    }

    private void paintRing(Graphics2D g, StyleInput input, double center, double size) {
        Graphics2D ring = (Graphics2D) g.create();
        ring.translate(center, size / 2);
        double ringWidth = input.get(RING_WIDTH);
        double radius = (size - ringWidth) / 2;
        if (scale == null) {
            Drawing.line(ring, new Arc2D.Double(-radius, -radius, 2 * radius, 2 * radius, 0, 360, Arc2D.OPEN),
                    input.color(Drawing.TRACK), ringWidth);
        } else {
            scale.paintRing(ring, input, radius, ringWidth, scale.signed() ? 270 : 0, SWEEP, 1);
        }
        double iconSize = input.get(ICON_SIZE);
        icon.draw(ring, -iconSize / 2, -iconSize / 2, iconSize, input.color(ICON));
        ring.dispose();
    }

    private boolean onRight(StyleInput input) {
        return input.get(side).equals("Right");
    }

    /** Round on the side of the ring; the other end has the corners that the user chose. */
    @Override
    protected Shape panelShape(StyleInput input, double panelWidth, double panelHeight) {
        RoundRectangle2D box = (RoundRectangle2D) super.panelShape(input, panelWidth, panelHeight);
        double x = box.getX();
        double y = box.getY();
        double w = box.getWidth();
        double h = box.getHeight();
        double corner = Math.min(box.getArcWidth(), h);
        Path2D shape = new Path2D.Double();
        shape.append(new Arc2D.Double(x, y, h, h, 270, -180, Arc2D.OPEN), true);
        shape.append(new Arc2D.Double(x + w - corner, y, corner, corner, 90, -90, Arc2D.OPEN), true);
        shape.append(new Arc2D.Double(x + w - corner, y + h - corner, corner, corner, 0, -90, Arc2D.OPEN), true);
        shape.closePath();
        return onRight(input) ? new AffineTransform(-1, 0, 0, 1, panelWidth, 0).createTransformedShape(shape) : shape;
    }
}
