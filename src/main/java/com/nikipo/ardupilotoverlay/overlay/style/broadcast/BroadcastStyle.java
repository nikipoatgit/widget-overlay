package com.nikipo.ardupilotoverlay.overlay.style.broadcast;

import com.nikipo.ardupilotoverlay.overlay.style.BaseStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.Reading;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ChoiceProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/** A flat graphic with a label and a value in condensed type. */
abstract class BroadcastStyle extends BaseStyle {

    final Subject subject;
    final Reading reading;
    final ColorProperty labelColor;
    final ColorProperty accent = Drawing.accent(Broadcast.BLUE);
    final ChoiceProperty font;
    final NumberProperty valueSize;
    final NumberProperty labelSize;

    BroadcastStyle(String id, String name, Subject subject, PanelLook look, String labelColor,
                   double valueSize, double labelSize) {
        super(Broadcast.CATEGORY, id, name, look);
        this.subject = subject;
        this.reading = subject.reading();
        this.labelColor = Drawing.labelColor(labelColor);
        this.font = Broadcast.font(id);
        this.valueSize = Broadcast.valueSize(id, valueSize);
        this.labelSize = Broadcast.labelSize(id, labelSize);
    }

    /** What only this style offers; text and colours are added to them. */
    protected abstract List<StyleProperty<?>> styleProperties();

    ColorProperty textColor() {
        return Drawing.TEXT;
    }

    @Override
    protected final List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(reading.properties());
        all.addAll(List.of(textColor(), labelColor, accent, font, valueSize, labelSize));
        all.addAll(styleProperties());
        return all;
    }

    final BroadcastFigure figure(StyleInput input) {
        return BroadcastFigure.of(subject, input, Lettering.of(input.get(font), input.get(valueSize)));
    }

    final Lettering caption(StyleInput input) {
        return Broadcast.caption(input.get(font), input.get(labelSize));
    }

    final String label(StyleInput input) {
        return input.get(reading.label());
    }

    final void block(Graphics2D g, StyleInput input, double x, double y, double width, double height, Color color) {
        Broadcast.block(g, this, input, new Rectangle2D.Double(x, y, width, height), color);
    }
}
