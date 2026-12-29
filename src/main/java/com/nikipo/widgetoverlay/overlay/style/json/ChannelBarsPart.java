package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.style.Drawing;
import com.nikipo.widgetoverlay.overlay.style.Lettering;
import com.nikipo.widgetoverlay.overlay.style.Subject;
import com.nikipo.widgetoverlay.overlay.widget.Channels;
import com.nikipo.widgetoverlay.overlay.widget.Channels.Channel;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;
import com.nikipo.widgetoverlay.overlay.widget.WidgetStyle.Size;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Area;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import java.util.function.ToIntFunction;
import java.util.stream.IntStream;

/**
 * One bar for each channel, with its name or number at the start and its value at the end. Texts beside upright bars
 * are turned if they are wider than the bars are apart.
 *
 * <ul>
 * <li>"width" and "height": how long lying and upright bars are, together with their texts. The other direction
 * follows from the number of channels</li>
 * <li>"upright": whether the bars stand beside each other and fill upwards, a condition. If false, they lie below
 * each other and fill to the right</li>
 * <li>"most": how many channels are shown, up to 16</li>
 * <li>"from" and "to": microseconds at the empty and at the full end of a bar</li>
 * <li>"names": whether the name of the channel is shown instead of its number, a condition</li>
 * <li>"values": whether the microseconds are shown, a condition</li>
 * <li>"beside": whether the texts are outside of the bars, a condition. They are inside if it is left out</li>
 * <li>"thickness": of a bar. Bars with texts inside, and bars without this field, are as thick as the text needs</li>
 * <li>"gap": room between two bars, or between their texts if these are thicker</li>
 * <li>"corners": radius of the corners of a bar, 0 if left out</li>
 * <li>"font" and "textSize": of names and values. Texts without enough room get smaller</li>
 * <li>"color", "track" and "textColor": of the filled part, of the whole bar behind it and of the texts</li>
 * <li>"middle": colour of a thin mark in the middle of every bar, none if left out</li>
 * <li>"marks": whether these marks are shown, a condition</li>
 * </ul>
 */
final class ChannelBarsPart implements Part {

    private static final int MOST = 16;
    private static final String MISSING = "--";
    /** All values take the room of this one, so the bars do not change their length. */
    private static final String WIDEST_VALUE = "0000";
    /** The names never take more than this part of the length. */
    private static final double NAME_SHARE = 0.5;
    private static final double MARK_WIDTH = 2;
    /** Texts of a channel without a signal are fainter. */
    private static final double NO_SIGNAL = 0.55;

    private final ToDoubleFunction<StyleInput> width;
    private final ToDoubleFunction<StyleInput> height;
    private final Predicate<StyleInput> upright;
    private final ToIntFunction<StyleInput> most;
    private final ToDoubleFunction<StyleInput> from;
    private final ToDoubleFunction<StyleInput> to;
    private final Predicate<StyleInput> names;
    private final Predicate<StyleInput> values;
    private final Predicate<StyleInput> beside;
    private final ToDoubleFunction<StyleInput> thickness;
    private final ToDoubleFunction<StyleInput> gap;
    private final ToDoubleFunction<StyleInput> corners;
    private final Function<StyleInput, String> font;
    private final ToDoubleFunction<StyleInput> textSize;
    private final Function<StyleInput, Color> color;
    private final Function<StyleInput, Color> track;
    private final Function<StyleInput, Color> textColor;
    private final Function<StyleInput, Color> middle;
    private final Predicate<StyleInput> marks;

    ChannelBarsPart(Fields fields) {
        if (fields.kind() != Subject.Kind.CHANNELS) {
            throw fields.error("needs channels, which " + fields.kind() + " does not have");
        }
        width = fields.numberFrom(1, "width");
        height = fields.numberFrom(1, "height");
        upright = fields.condition("upright");
        most = fields.count("most", MOST);
        from = fields.number("from");
        to = fields.number("to");
        names = fields.condition("names");
        values = fields.condition("values");
        beside = fields.has("beside") ? fields.condition("beside") : input -> false;
        thickness = fields.numberOr("thickness", 0);
        gap = fields.numberFrom(0, "gap");
        corners = fields.numberOr("corners", 0);
        font = fields.choice("font", Fields.FONTS);
        textSize = fields.numberFrom(1, "textSize");
        color = fields.color("color");
        track = fields.color("track");
        textColor = fields.color("textColor");
        middle = fields.has("middle") ? fields.color("middle") : null;
        marks = fields.condition("marks");
    }

    @Override
    public Size size(StyleInput input) {
        double across = channels(input).size() * step(input) - gap.applyAsDouble(input);
        return upright.test(input) ? new Size(across, height.applyAsDouble(input))
                : new Size(width.applyAsDouble(input), across);
    }

    /** From one bar to the next. */
    private double step(StyleInput input) {
        return Math.max(thickness.applyAsDouble(input), textRoom(input)) + gap.applyAsDouble(input);
    }

    private double textRoom(StyleInput input) {
        return textSize.applyAsDouble(input) * (beside.test(input) ? 1 : 1.5);
    }

    /** Channels without a signal stand for the real ones while there is no value. */
    private List<Channel> channels(StyleInput input) {
        int count = most.applyAsInt(input);
        if (input.value() instanceof Channels channels && !channels.all().isEmpty()) {
            return channels.all().subList(0, Math.min(channels.all().size(), count));
        }
        return IntStream.rangeClosed(1, count).mapToObj(number -> new Channel(number, MISSING, Double.NaN)).toList();
    }

    @Override
    public void paint(Graphics2D g, StyleInput input) {
        List<Channel> shown = channels(input);
        Size size = size(input);
        Graphics2D own = (Graphics2D) g.create();
        boolean standing = upright.test(input);
        if (standing) {
            // Upright bars are lying ones that are turned, so that everything below fills to the right.
            own.translate(0, size.height());
            own.rotate(-Math.PI / 2);
        }
        double step = step(input);
        double row = step - gap.applyAsDouble(input);
        boolean outside = beside.test(input);
        double thick = outside && thickness.applyAsDouble(input) > 0 ? thickness.applyAsDouble(input) : row;
        double length = standing ? size.height() : size.width();

        double space = textSize.applyAsDouble(input) * 0.5;
        Column value = values.test(input)
                ? column(input, List.of(WIDEST_VALUE), standing, step, length * NAME_SHARE / 2) : null;
        double end = value == null ? 0 : value.room + space;
        Column name = column(input, shown.stream().map(channel -> name(input, channel)).toList(), standing, step,
                outside ? length * NAME_SHARE : length - end - 2 * space);
        double barStart = outside ? name.room + space : 0;
        double barEnd = outside ? length - end : length;
        double edge = outside ? 0 : space;

        for (int i = 0; i < shown.size(); i++) {
            Channel channel = shown.get(i);
            double y = i * step + row / 2;
            paintBar(own, input, channel, new Rectangle2D.Double(barStart, y - thick / 2,
                    Math.max(1, barEnd - barStart), thick));
            boolean signal = Double.isFinite(channel.microseconds());
            Color ink = signal ? textColor.apply(input) : Drawing.faded(textColor.apply(input), NO_SIGNAL);
            // Turned names end at their bar, like those of a chart. In a list they begin at the same place.
            name.draw(own, name(input, channel), edge, y, standing && outside ? 1 : 0, ink);
            if (value != null) {
                value.draw(own, signal ? String.valueOf(Math.round(channel.microseconds())) : MISSING,
                        length - edge - value.room, y, standing && outside ? 0 : 1, ink);
            }
        }
        own.dispose();
    }

    private String name(StyleInput input, Channel channel) {
        return names.test(input) ? channel.name() : String.valueOf(channel.number());
    }

    private void paintBar(Graphics2D g, StyleInput input, Channel channel, Rectangle2D place) {
        double corner = 2 * Math.min(corners.applyAsDouble(input), Math.min(place.getWidth(), place.getHeight()) / 2);
        RoundRectangle2D bar = new RoundRectangle2D.Double(place.getX(), place.getY(), place.getWidth(),
                place.getHeight(), corner, corner);
        g.setColor(track.apply(input));
        g.fill(bar);
        double filled = Drawing.fraction(channel.microseconds(), from.applyAsDouble(input), to.applyAsDouble(input));
        Area part = new Area(bar);
        part.intersect(new Area(new Rectangle2D.Double(place.getX(), place.getY(), place.getWidth() * filled,
                place.getHeight())));
        g.setColor(color.apply(input));
        g.fill(part);
        if (middle != null && marks.test(input)) {
            g.setColor(middle.apply(input));
            g.fill(new Rectangle2D.Double(place.getCenterX() - MARK_WIDTH / 2, place.getY(), MARK_WIDTH,
                    place.getHeight()));
        }
    }

    /** All names or all values have the same size and direction. */
    private Column column(StyleInput input, List<String> texts, boolean standing, double step, double most) {
        Lettering lettering = Lettering.of(font.apply(input), textSize.applyAsDouble(input));
        double widest = texts.stream().mapToDouble(lettering::width).max().orElse(0);
        if (standing && widest <= step * 0.9) {
            return new Column(lettering, lettering.capitalHeight(), true);
        }
        double room = Math.max(1, Math.min(widest, most));
        return new Column(widest <= room ? lettering : lettering.resized(room / widest), room, false);
    }

    /**
     * How the texts of all channels are drawn.
     *
     * @param room  what they take of the length of the bars
     * @param level whether they are turned back beside upright bars
     */
    private record Column(Lettering lettering, double room, boolean level) {

        /** @param align where a text that is shorter than the room stands in it, from 0 to 1 */
        void draw(Graphics2D g, String text, double x, double y, double align, Color color) {
            if (level) {
                Graphics2D own = (Graphics2D) g.create();
                own.translate(x + room / 2, y);
                own.rotate(Math.PI / 2);
                lettering.drawCentered(own, text, 0, 0, color);
                own.dispose();
            } else {
                lettering.draw(g, text, x + (room - lettering.width(text)) * align, y + lettering.capitalHeight() / 2,
                        color);
            }
        }
    }
}
