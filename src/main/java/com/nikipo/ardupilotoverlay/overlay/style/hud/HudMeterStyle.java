package com.nikipo.ardupilotoverlay.overlay.style.hud;

import com.nikipo.ardupilotoverlay.overlay.style.BaseStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Limits;
import com.nikipo.ardupilotoverlay.overlay.style.NumberReading;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.List;

/** A small line drawing that fills up, with the value beside it. Subclasses draw the picture. */
abstract class HudMeterStyle extends BaseStyle {

    private static final double GAP = 20;

    private final NumberReading reading;
    private final Limits limits;
    private final HudText text;
    private final NumberProperty width;
    private final NumberProperty height;
    private final NumberProperty parts;
    private final double align;

    HudMeterStyle(StyleCategory category, String id, String name, Subject subject, double width, double height,
                  double parts) {
        super(category, id, name, PanelLook.none());
        this.reading = subject.number();
        this.limits = new Limits(subject);
        this.text = new HudText(id, subject, HudLook.GREEN, 46, true);
        this.width = new NumberProperty(key(id, "width"), "Meter width", width, 40, 500, 10, Section.LAYOUT);
        this.height = new NumberProperty(key(id, "height"), "Meter height", height, 20, 200, 2, Section.LAYOUT);
        this.parts = new NumberProperty(key(id, "parts"), "Steps", parts, 2, 30, 1, Section.SCALE);
        this.align = subject.right() ? 1 : 0;
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = text.properties();
        all.addAll(limits.properties());
        all.addAll(HudLook.LEVELS.properties());
        all.addAll(List.of(width, height, HudLook.TRACK, parts, HudLook.lineWidth()));
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return text.applies(property, input);
    }

    @Override
    protected final Size contentSize(StyleInput input) {
        return new Size(Math.max(text.captionWidth(input), rowWidth(input)), text.captionHeight(input)
                + Math.max(input.get(height), text.value(input).height()));
    }

    @Override
    protected final void paintContent(Graphics2D g, StyleInput input) {
        Size size = contentSize(input);
        text.paintCaption(g, input, 0, 0, size.width(), align);
        g.translate(align * (size.width() - rowWidth(input)), text.captionHeight(input));

        double rowHeight = size.height() - text.captionHeight(input);
        double value = reading.value(input);
        double fraction = Double.isFinite(value) ? limits.fraction(input, value) : 0;
        Graphics2D picture = (Graphics2D) g.create();
        picture.translate(0, (rowHeight - input.get(height)) / 2);
        paintPicture(picture, input, new Size(input.get(width), input.get(height)), fraction * input.get(parts),
                input.get(parts).intValue());
        picture.dispose();
        text.value(input).draw(g, input.get(width) + GAP, rowHeight / 2, align, text.color(input),
                text.labelColor(input));
    }

    private double rowWidth(StyleInput input) {
        return input.get(width) + GAP + text.value(input).width();
    }

    /**
     * Draws the picture.
     *
     * @param filled how many of the steps are reached; the last one may be reached in part
     */
    abstract void paintPicture(Graphics2D g, StyleInput input, Size size, double filled, int parts);

    Color lineColor(StyleInput input) {
        return text.color(input);
    }

    /** The colour of one step: that of the level if it is reached, otherwise that of the unfilled part. */
    static Color stepColor(StyleInput input, double filled, int parts, int step) {
        return Drawing.mix(input.color(HudLook.TRACK), HudLook.LEVELS.of(input, filled / parts), filled - step);
    }
}
