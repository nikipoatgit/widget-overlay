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
import java.awt.geom.RoundRectangle2D;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import java.util.function.ToIntFunction;

/**
 * One bar for each channel, with its name and number.
 *
 * <ul>
 * <li>"width" and "height": of all bars together with their texts. A row or column gives the one that is left out</li>
 * <li>"upright": whether the bars stand beside each other and fill upwards, a condition. If false, they lie below
 * each other and fill to the right</li>
 * <li>"most": how many channels are shown, up to 16</li>
 * <li>"from" and "to": microseconds at the empty and at the full end of a bar</li>
 * <li>"names": whether the name of the channel is shown, a condition</li>
 * <li>"values": whether the microseconds are shown, a condition</li>
 * <li>"gap": room between two bars</li>
 * <li>"corners": radius of the corners of a bar, 0 if left out</li>
 * <li>"font" and "textSize": of names and values</li>
 * <li>"color", "track" and "textColor": of the filled part, of the whole bar behind it and of the texts</li>
 * </ul>
 */
final class ChannelBarsPart extends SizedPart {

    private static final int MOST = 16;

    private final Predicate<StyleInput> upright;
    private final ToIntFunction<StyleInput> most;
    private final ToDoubleFunction<StyleInput> from;
    private final ToDoubleFunction<StyleInput> to;
    private final Predicate<StyleInput> names;
    private final Predicate<StyleInput> values;
    private final ToDoubleFunction<StyleInput> gap;
    private final ToDoubleFunction<StyleInput> corners;
    private final Function<StyleInput, String> font;
    private final ToDoubleFunction<StyleInput> textSize;
    private final Function<StyleInput, Color> color;
    private final Function<StyleInput, Color> track;
    private final Function<StyleInput, Color> textColor;

    ChannelBarsPart(Fields fields) {
        super(fields);
        if (fields.kind() != Subject.Kind.CHANNELS) {
            throw fields.error("needs channels, which " + fields.kind() + " does not have");
        }
        upright = fields.condition("upright");
        most = fields.count("most", MOST);
        from = fields.number("from");
        to = fields.number("to");
        names = fields.condition("names");
        values = fields.condition("values");
        gap = fields.numberFrom(0, "gap");
        corners = fields.numberOr("corners", 0);
        font = fields.choice("font", Fields.FONTS);
        textSize = fields.numberFrom(1, "textSize");
        color = fields.color("color");
        track = fields.color("track");
        textColor = fields.color("textColor");
    }

    @Override
    void paintArea(Graphics2D g, StyleInput input, Size size) {
        if (!(input.value() instanceof Channels channels) || channels.all().isEmpty()) {
            return;
        }
        List<Channel> shown = channels.all().subList(0, Math.min(channels.all().size(), most.applyAsInt(input)));
        boolean standing = upright.test(input);
        double step = (standing ? size.width() : size.height()) / shown.size();
        double thickness = Math.max(1, step - gap.applyAsDouble(input));
        for (int i = 0; i < shown.size(); i++) {
            Channel channel = shown.get(i);
            double start = i * step + (step - thickness) / 2;
            double filled = Drawing.fraction(channel.microseconds(), from.applyAsDouble(input),
                    to.applyAsDouble(input));
            g.setColor(track.apply(input));
            g.fill(standing ? bar(input, start, 0, thickness, size.height())
                    : bar(input, 0, start, size.width(), thickness));
            if (filled > 0) {
                g.setColor(color.apply(input));
                g.fill(standing ? bar(input, start, size.height() * (1 - filled), thickness, size.height() * filled)
                        : bar(input, 0, start, size.width() * filled, thickness));
            }
            Lettering lettering = Lettering.of(font.apply(input), textSize.applyAsDouble(input));
            String text = (names.test(input) ? channel.name() : String.valueOf(channel.number()))
                    + (values.test(input) && Double.isFinite(channel.microseconds())
                            ? " " + Math.round(channel.microseconds()) : "");
            double room = standing ? step : size.width();
            lettering.fitting(text, room).drawCentered(g, text,
                    standing ? start + thickness / 2 : size.width() / 2,
                    standing ? size.height() / 2 : start + thickness / 2, textColor.apply(input));
        }
    }

    private RoundRectangle2D bar(StyleInput input, double x, double y, double width, double height) {
        double corner = 2 * corners.applyAsDouble(input);
        return new RoundRectangle2D.Double(x, y, width, height, corner, corner);
    }
}
