package com.nikipo.ardupilotoverlay.overlay.style;

import com.nikipo.ardupilotoverlay.overlay.widget.Position;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ChoiceProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.TextProperty;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Latitude and longitude together, each with its own correction. */
public final class PositionReading implements Reading {

    private static final TextProperty LABEL = new TextProperty("label", "Label", "POSITION", Section.CONTENT);
    private static final ChoiceProperty FORMAT = new ChoiceProperty("format", "Format", "Decimal",
            List.of("Decimal", "Minutes, seconds"), Section.CONTENT);
    private static final NumberProperty DECIMALS = NumberReading.decimals(6);
    private static final Adjustment LATITUDE =
            Adjustment.named("latitudeMultiplier", "latitudeOffset", "Latitude");
    private static final Adjustment LONGITUDE =
            Adjustment.named("longitudeMultiplier", "longitudeOffset", "Longitude");

    /** Decimals have no meaning in minutes and seconds. */
    static boolean applies(StyleProperty<?> property, StyleInput input) {
        return property != DECIMALS || input.get(FORMAT).equals("Decimal");
    }

    @Override
    public TextProperty label() {
        return LABEL;
    }

    @Override
    public String text(StyleInput input) {
        return input.value() instanceof Position ? latitude(input) + "   " + longitude(input) : MISSING;
    }

    public String latitude(StyleInput input) {
        return input.value() instanceof Position position
                ? format(input, LATITUDE.apply(input, position.latitude()), "N", "S") : MISSING;
    }

    public String longitude(StyleInput input) {
        return input.value() instanceof Position position
                ? format(input, LONGITUDE.apply(input, position.longitude()), "E", "W") : MISSING;
    }

    @Override
    public List<StyleProperty<?>> properties() {
        List<StyleProperty<?>> all = new ArrayList<>(List.of(LABEL, FORMAT, DECIMALS));
        all.addAll(LATITUDE.properties());
        all.addAll(LONGITUDE.properties());
        return all;
    }

    private static String format(StyleInput input, double degrees, String positive, String negative) {
        if (!Double.isFinite(degrees)) {
            return MISSING;
        }
        String direction = degrees < 0 ? negative : positive;
        double size = Math.abs(degrees);
        if (input.get(FORMAT).equals("Decimal")) {
            return NumberReading.format(size, input.get(DECIMALS).intValue()) + "° " + direction;
        }
        // Rounded first, so that 59.96 seconds never shows as 60.0.
        long tenths = Math.round(size * 36_000);
        return String.format(Locale.ROOT, "%d°%02d'%04.1f\" %s",
                tenths / 36_000, tenths / 600 % 60, tenths % 600 / 10.0, direction);
    }
}
