package com.nikipo.ardupilotoverlay.overlay.style;

import com.nikipo.ardupilotoverlay.overlay.model.UnitSystem;
import com.nikipo.ardupilotoverlay.overlay.widget.Attitude;
import com.nikipo.ardupilotoverlay.overlay.widget.Position;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Values as text, and the drawing helpers for text. */
class ReadingTest {

    private static StyleInput input(Object value, Map<String, Object> properties) {
        return new StyleInput(value, properties, UnitSystem.METRIC);
    }

    @Test
    void formatsNumbersWithTheChosenProperties() {
        NumberReading reading = new NumberReading("HEIGHT", "m", 1);
        assertEquals("12.3", reading.text(input(12.345, Map.of())));
        assertEquals("m", reading.unit(input(12.345, Map.of())));
        assertEquals("29.69", reading.text(input(12.345, Map.of("decimals", 2, "scale", 2.0, "offset", 5.0))));
        assertEquals("0.0", reading.text(input(-0.01, Map.of())), "no minus sign on zero");
        assertEquals("-0.1", reading.text(input(-0.1, Map.of())));
        assertEquals("--", reading.text(input(null, Map.of())));
        assertEquals("--", reading.text(input(Double.NaN, Map.of())));
        assertEquals("", reading.unit(input(null, Map.of())));

        StyleInput imperial = new StyleInput(100, Map.of(), UnitSystem.IMPERIAL);
        assertEquals("328.1", reading.text(imperial));
        assertEquals("ft", reading.unit(imperial));
    }

    @Test
    void formatsPositions() {
        PositionReading reading = new PositionReading();
        Position position = new Position(19.520851, -73.5);
        assertEquals("19.520851° N   73.500000° W", reading.text(input(position, Map.of())));
        Map<String, Object> minutes = Map.of("format", "Minutes, seconds");
        assertEquals("19°31'15.1\" N   73°30'00.0\" W", reading.text(input(position, minutes)));
        assertEquals("20°00'00.0\" N", reading.latitude(input(new Position(19.9999999, 0), minutes)));
        assertEquals("20.520851° N", reading.latitude(input(position, Map.of("latitudeOffset", 1.0))));
        assertEquals("--", reading.text(input(null, Map.of())));
    }

    @Test
    void rollAndPitchAreCorrectedSeparately() {
        StyleInput input = input(new Attitude(10, 5), Map.of("rollMultiplier", -1.0, "pitchOffset", 2.0));
        assertEquals(new Attitude(-10, 7), AttitudeReading.attitude(input));
        assertEquals("-10°  /  7°", new AttitudeReading().text(input));
    }

    @Test
    void judgesFlightModes() {
        StatusReading reading = new StatusReading("MODE", StatusReading::flightMode);
        assertEquals(StatusReading.Level.WARNING, reading.level(input("RTL", Map.of())));
        assertEquals(StatusReading.Level.AUTOMATIC, reading.level(input("AUTO", Map.of())));
        assertEquals(StatusReading.Level.NEUTRAL, reading.level(input("FBWA", Map.of())));
        assertEquals("ALT HOLD", reading.text(input("ALT_HOLD", Map.of())));
    }

    @Test
    void digitsAreEquallyWide() {
        for (String font : Lettering.NAMES) {
            assertEquals(Lettering.of(font, 50).width("111.1"), Lettering.of(font, 50).width("808.0"), 1e-3, font);
        }
    }

    @Test
    void namesCompassDirections() {
        assertEquals("N", Compass.name(360));
        assertEquals("NW", Compass.name(-45));
        assertEquals("15", Compass.name(375));
    }
}
