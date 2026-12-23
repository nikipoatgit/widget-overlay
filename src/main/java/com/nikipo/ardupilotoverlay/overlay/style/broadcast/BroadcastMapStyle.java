package com.nikipo.ardupilotoverlay.overlay.style.broadcast;

import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.MapLook;
import com.nikipo.ardupilotoverlay.overlay.style.MapStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Reading;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ChoiceProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/** The flight path below a coloured header with the label. */
final class BroadcastMapStyle extends MapStyle {

    private static final ColorProperty HEADER =
            new ColorProperty("broadcastMap.header", "Header", Broadcast.BLUE, Section.COLORS);
    private static final ColorProperty LABEL_COLOR = Drawing.labelColor("#ffffffff");
    private static final FlagProperty SHOW_HEADER =
            new FlagProperty("broadcastMap.showHeader", "Show header", true, Section.CONTENT);
    private static final NumberProperty HEADER_HEIGHT =
            new NumberProperty("broadcastMap.headerHeight", "Header height", 40.0, 24, 120, 2, Section.LAYOUT);
    private static final NumberProperty LABEL_SIZE = Broadcast.labelSize("broadcastMap", 25);
    private static final ChoiceProperty LABEL_FONT = new ChoiceProperty("broadcastMap.labelFont", "Label font",
            "Saira", Lettering.NAMES, Section.TEXT);
    private static final double SPACE = 16;

    private final Reading reading;

    BroadcastMapStyle(String id, String name, Subject subject, MapLook look) {
        super(Broadcast.CATEGORY, id, name, look);
        this.reading = subject.reading();
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(reading.properties());
        all.addAll(List.of(SHOW_HEADER, HEADER_HEIGHT, HEADER, LABEL_COLOR, LABEL_FONT, LABEL_SIZE));
        all.addAll(super.contentProperties());
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        boolean ofHeader = property == reading.label() || property == HEADER_HEIGHT || property == HEADER
                || property == LABEL_COLOR || property == LABEL_FONT || property == LABEL_SIZE;
        return ofHeader ? input.get(SHOW_HEADER) : super.contentApplies(property, input);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        Size map = super.contentSize(input);
        return new Size(map.width(), map.height() + headerHeight(input));
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        double header = headerHeight(input);
        if (header > 0) {
            double width = super.contentSize(input).width();
            String label = input.get(reading.label());
            Broadcast.block(g, this, input, new Rectangle2D.Double(0, 0, width, header), input.color(HEADER));
            Lettering font = Broadcast.caption(input.get(LABEL_FONT), input.get(LABEL_SIZE))
                    .fitting(label, width - 2 * SPACE);
            Broadcast.text(g, font, label, SPACE, header / 2, input.color(LABEL_COLOR));
        }
        g.translate(0, header);
        super.paintContent(g, input);
    }

    private static double headerHeight(StyleInput input) {
        return input.get(SHOW_HEADER) ? Broadcast.height(input.get(HEADER_HEIGHT),
                Lettering.of(input.get(LABEL_FONT), input.get(LABEL_SIZE)).capitalHeight()) : 0;
    }
}
