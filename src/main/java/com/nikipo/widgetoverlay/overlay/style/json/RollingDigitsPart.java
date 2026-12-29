package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.style.Drawing;
import com.nikipo.widgetoverlay.overlay.style.Lettering;
import com.nikipo.widgetoverlay.overlay.style.NumberReading;
import com.nikipo.widgetoverlay.overlay.style.Reading;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;
import com.nikipo.widgetoverlay.overlay.widget.WidgetStyle.Size;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Area;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import java.util.function.ToIntFunction;

/**
 * The value like in a mechanical counter: the last digit stands on a drum that rolls with the value, and takes the
 * others along when it goes from 9 to 0. Suits altitudes, distances and other numbers that change steadily.
 *
 * <p>"digits" is the room before the decimal point, which grows for longer numbers. "window" is the colour behind the
 * digits; the window is higher at the drum, which shows a little of the "neighbours". The space left of the drum
 * above and below the other digits can hold "above" and "below", two more parts such as the label and the unit.
 * The corners have "cornerHeight" each, and the parts keep "margin" from the left, "top" and "bottom" from the edges.
 * "cornerWidth" is the most that "above" may add to the width.
 */
final class RollingDigitsPart implements Part {

    private static final int MOST_DIGITS = 20;
    /** Longer numbers than a double can tell apart are only drawn in part. */
    private static final double HIGHEST = 1e17;
    private static final double CORNERS = 8;

    private final NumberReading reading;
    private final Typeface typeface;
    private final ToDoubleFunction<StyleInput> size;
    private final Function<StyleInput, Color> color;
    private final Function<StyleInput, Color> window;
    private final ToIntFunction<StyleInput> digits;
    private final Predicate<StyleInput> neighbours;
    private final double margin;
    private final double top;
    private final double bottom;
    private final double cornerHeight;
    private final double cornerWidth;
    private final Corner above;
    private final Corner below;

    /** A part that stands beside the drum, unless its condition hides it. */
    private record Corner(Part part, Predicate<StyleInput> when) {

        static Corner read(Fields fields, String name) {
            return fields.has(name) ? fields.object(name, one -> new Corner(Parts.read(one), one.condition("when")))
                    : new Corner(null, input -> false);
        }

        Size size(StyleInput input, Size room) {
            return when.test(input) ? part.size(input, room) : POINT;
        }

        void paint(Graphics2D g, StyleInput input, Size room, double x, double y) {
            if (when.test(input)) {
                Graphics2D own = (Graphics2D) g.create();
                own.translate(x, y);
                part.paint(own, input, room);
                own.dispose();
            }
        }
    }

    RollingDigitsPart(Fields fields) {
        reading = fields.numberReading();
        typeface = Typeface.read(fields);
        size = fields.numberFrom(1, "size");
        color = fields.color("color");
        window = fields.color("window");
        digits = fields.count("digits", MOST_DIGITS);
        neighbours = fields.condition("neighbours");
        margin = fields.has("margin") ? fields.constant("margin") : 0;
        top = fields.has("top") ? fields.constant("top") : 0;
        bottom = fields.has("bottom") ? fields.constant("bottom") : 0;
        cornerHeight = fields.has("cornerHeight") ? fields.constant("cornerHeight") : 0;
        cornerWidth = fields.has("cornerWidth") ? fields.constant("cornerWidth") : 0;
        above = Corner.read(fields, "above");
        below = Corner.read(fields, "below");
    }

    @Override
    public Size size(StyleInput input) {
        Layout layout = new Layout(input);
        return new Size(layout.left + layout.drum, layout.height);
    }

    @Override
    public void paint(Graphics2D g, StyleInput input) {
        Layout layout = new Layout(input);
        paintWindow(g, input, layout);
        Color ink = color.apply(input);
        double middle = layout.height / 2;
        double baseline = middle + layout.font.capitalHeight() / 2;
        if (Double.isFinite(layout.scaled)) {
            for (int place = 0; place < layout.places; place++) {
                paintDigit(g, input, layout, place);
            }
            if (layout.decimals > 0) {
                layout.font.drawCentered(g, ".", layout.pointX, middle, ink);
            }
            if (layout.negative) {
                layout.font.draw(g, "-", layout.signX, baseline, ink);
            }
        } else {
            layout.font.draw(g, Reading.MISSING, layout.left - 8 - layout.font.width(Reading.MISSING), baseline, ink);
        }
        Size room = new Size(layout.left - margin - 8, cornerHeight);
        above.paint(g, input, room, margin, top);
        below.paint(g, input, room, margin, layout.height - bottom - below.size(input, room).height());
    }

    private void paintWindow(Graphics2D g, StyleInput input, Layout layout) {
        double whole = layout.font.capitalHeight() * 1.4;
        Area area = new Area(new RoundRectangle2D.Double(layout.digitsLeft, (layout.height - whole) / 2,
                layout.left + layout.drum - layout.digitsLeft, whole, 2 * CORNERS, 2 * CORNERS));
        area.add(new Area(new RoundRectangle2D.Double(layout.left, 0, layout.drum, layout.height, 2 * CORNERS,
                2 * CORNERS)));
        g.setColor(window.apply(input));
        g.fill(area);
    }

    private void paintDigit(Graphics2D g, StyleInput input, Layout layout, int place) {
        double unit = Math.pow(10, place);
        double position = place == 0 ? layout.scaled
                : Math.floor(layout.scaled / unit) + Math.max(0, layout.scaled % unit - (unit - 1));
        double capitals = layout.font.capitalHeight();
        double row = capitals * 1.45;
        double x = layout.digitX(place);
        double middle = layout.height / 2;
        // The drum shows a little of the next digits; the others only while they turn.
        double visible = place == 0 && neighbours.test(input) ? middle : capitals * 0.62;
        Graphics2D digit = (Graphics2D) g.create();
        digit.clip(new Rectangle2D.Double(x - layout.digit, middle - visible, 2 * layout.digit, 2 * visible));
        long nearest = Math.round(position);
        for (long shown = Math.max(0, nearest - 1); shown <= nearest + 1; shown++) {
            // No zeros in front of the number.
            if (shown == 0 && place > layout.decimals) {
                continue;
            }
            double distance = position - shown;
            double strength = Math.max(0, 1 - Math.pow(Math.abs(distance) / 1.6, 2));
            layout.font.drawCentered(digit, String.valueOf(shown % 10), x, middle + distance * row,
                    Drawing.faded(color.apply(input), strength));
        }
        digit.dispose();
    }

    /** Measures the digits. Their number only grows when the value needs more than there is room for. */
    private final class Layout {
        final int decimals;
        final Lettering font;
        final double digit;
        final double point;
        /** The value in units of the last digit. */
        final double scaled;
        final boolean negative;
        final int places;
        /** Where the drum begins. */
        final double left;
        final double drum;
        final double height;
        final double pointX;
        final double signX;
        final double digitsLeft;

        Layout(StyleInput input) {
            double value = reading.value(input);
            decimals = input.get(reading.decimals()).intValue();
            font = typeface.of(input, size.applyAsDouble(input));
            digit = font.width("0") * 1.04;
            point = decimals > 0 ? font.width(".") : 0;
            double sign = font.width("-") + 4;
            scaled = Double.isFinite(value) ? Math.min(HIGHEST, Math.abs(value) * Math.pow(10, decimals)) : Double.NaN;
            negative = value < 0 && Math.round(scaled) > 0;
            int needed = Double.isFinite(value) ? String.valueOf((long) scaled + 1).length() : 1;
            int shown = Math.max(decimals + 1, needed);
            places = Math.max(shown, digits.applyAsInt(input) + decimals);
            drum = digit + 18;
            height = font.capitalHeight() * 1.6 + 2 * cornerHeight;
            // A minus sign takes the place of an unused digit.
            double numbers = (places - 1) * digit + point + (negative && shown == places ? sign : 0);
            double label = above.size(input, UNLIMITED).width();
            left = margin + Math.max(numbers + 6, Math.min(cornerWidth, label) + 8);
            digitsLeft = left - numbers - 10;
            pointX = decimals == 1 ? left - 4 - point / 2 : left - 6 - (decimals - 1) * digit - point / 2;
            signX = digitX(shown - 1) - digit / 2 - sign;
        }

        /** The middle of a digit, counted from the last one. */
        double digitX(int place) {
            return place == 0 ? left + drum / 2
                    : left - 6 - (place - 0.5) * digit - (place >= decimals ? point : 0);
        }
    }
}
