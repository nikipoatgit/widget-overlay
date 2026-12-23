package com.nikipo.ardupilotoverlay.overlay.style.cockpit;

import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.Reading;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Area;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;

/** An altimeter window: large digits, the last of them on a drum that rolls with the value. */
final class CockpitDrumStyle extends CockpitStyle {

    private static final String ID = "cockpitDrum";
    private static final NumberProperty VALUE_SIZE =
            new NumberProperty(key(ID, "valueSize"), "Value size", 54.0, 24, 120, 2, Section.TEXT);
    private static final ColorProperty WINDOW =
            new ColorProperty(key(ID, "window"), "Drum", "#05090fd9", Section.COLORS);
    private static final FlagProperty NEIGHBOURS =
            new FlagProperty(key(ID, "neighbours"), "Show next digits", true, Section.DETAILS);
    private static final FlagProperty SHOW_UNIT =
            new FlagProperty(key(ID, "showUnit"), "Show unit", true, Section.CONTENT);

    private static final double MARGIN = 14;
    private static final double SMALL = 20;
    private static final double MAX_LABEL = 150;

    private final NumberProperty digits;

    CockpitDrumStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Rolling digits", PanelLook.box(GLASS, 8, 0), subject);
        int usual = String.valueOf((long) subject.max()).length();
        this.digits = new NumberProperty(key(ID, "digits"), "Room for digits", (double) usual, 1, 6, 1, Section.LAYOUT);
    }

    /** The turning digit is always the last one, so it cannot move to the other side. */
    @Override
    protected boolean canFlip() {
        return false;
    }

    @Override
    List<StyleProperty<?>> instrumentProperties() {
        return List.of(SHOW_UNIT, digits, WINDOW, VALUE_SIZE, NEIGHBOURS);
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return property != reading.unit() ? super.contentApplies(property, input) : input.get(SHOW_UNIT);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        Layout layout = new Layout(input);
        return new Size(layout.left + layout.drum, layout.height);
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        Layout layout = new Layout(input);
        g.setColor(input.color(WINDOW));
        // The whole number stands in one window, which is higher at the turning digit.
        double whole = layout.font.capitalHeight() * 1.4;
        Area window = new Area(new RoundRectangle2D.Double(layout.digitsLeft, (layout.height - whole) / 2,
                layout.left + layout.drum - layout.digitsLeft, whole, 16, 16));
        window.add(new Area(new RoundRectangle2D.Double(layout.left, 0, layout.drum, layout.height, 16, 16)));
        g.fill(window);
        Color text = input.color(TEXT);
        double middle = layout.height / 2;
        if (Double.isFinite(layout.scaled)) {
            for (int place = 0; place < layout.places; place++) {
                paintDigit(g, input, layout, place);
            }
            if (layout.decimals > 0) {
                layout.font.drawCentered(g, ".", layout.pointX, middle, text);
            }
            if (layout.negative) {
                layout.font.draw(g, "-", layout.signX,
                        middle + layout.font.capitalHeight() / 2, text);
            }
        } else {
            drawRight(g, layout.font, Reading.MISSING, layout.left - 8, middle + layout.font.capitalHeight() / 2, text);
        }

        Color small = input.color(LABEL_COLOR);
        String label = label(input);
        Lettering labelFont = labelLettering(label, SMALL, layout.left - MARGIN - 8);
        labelFont.draw(g, label, MARGIN, 13 + labelFont.capitalHeight(), small);
        if (input.get(SHOW_UNIT)) {
            String unit = reading.unit(input);
            labelLettering(unit, SMALL, layout.left - MARGIN - 8).draw(g, unit, MARGIN, layout.height - 14, small);
        }
    }

    /** Like in a counter, a digit starts to turn when the one after it goes from 9 to 0. */
    private static void paintDigit(Graphics2D g, StyleInput input, Layout layout, int place) {
        double size = Math.pow(10, place);
        double position = place == 0 ? layout.scaled
                : Math.floor(layout.scaled / size) + Math.max(0, layout.scaled % size - (size - 1));
        double row = layout.font.capitalHeight() * 1.45;
        double x = layout.digitX(place);
        double middle = layout.height / 2;
        boolean drum = place == 0;
        // The drum shows a little of the next digits; the others only while they turn.
        double visible = drum && input.get(NEIGHBOURS) ? middle : layout.font.capitalHeight() * 0.62;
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
                    Drawing.faded(input.color(TEXT), strength));
        }
        digit.dispose();
    }

    /** Measures the digits. Their number only grows when the value needs more than the user made room for. */
    private final class Layout {
        final int decimals;
        final Lettering font;
        final double digit;
        final double point;
        /** The value in units of the last digit. */
        final double scaled;
        final boolean negative;
        final int places;
        final double left;
        final double drum;
        final double height;
        final double pointX;
        final double signX;
        final double digitsLeft;

        Layout(StyleInput input) {
            double value = reading.value(input);
            decimals = input.get(reading.decimals()).intValue();
            font = lettering(input, input.get(VALUE_SIZE));
            digit = font.width("0") * 1.04;
            point = decimals > 0 ? font.width(".") : 0;
            double sign = font.width("-") + 4;
            scaled = Math.abs(value) * Math.pow(10, decimals);
            negative = value < 0 && Math.round(scaled) > 0;
            int needed = Double.isFinite(value) ? String.valueOf((long) scaled + 1).length() : 1;
            int shown = Math.max(decimals + 1, needed);
            places = Math.max(shown, input.get(digits).intValue() + decimals);
            drum = digit + 18;
            height = font.capitalHeight() * 1.6 + 2 * (SMALL + 6);
            // A minus sign takes the place of an unused digit.
            double numbers = (places - 1) * digit + point + (negative && shown == places ? sign : 0);
            left = MARGIN + Math.max(numbers + 6,
                    Math.min(MAX_LABEL, Lettering.label(SMALL).width(label(input))) + 8);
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
