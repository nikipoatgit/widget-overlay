package com.nikipo.widgetoverlay.overlay.style;

import com.nikipo.widgetoverlay.overlay.model.UnitSystem;
import com.nikipo.widgetoverlay.overlay.widget.Attitude;
import com.nikipo.widgetoverlay.overlay.widget.Position;
import com.nikipo.widgetoverlay.overlay.widget.Section;
import com.nikipo.widgetoverlay.overlay.widget.Sticks;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;
import com.nikipo.widgetoverlay.overlay.widget.StyleProperty.NumberProperty;
import com.nikipo.widgetoverlay.overlay.widget.Target;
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
        assertEquals("338.1", reading.text(new StyleInput(100, Map.of("offset", 10.0), UnitSystem.IMPERIAL)),
                "the offset is in the shown unit");
    }

    @Test
    void directionsStayWithinTheCircle() {
        NumberReading direction = new NumberReading("HEADING", "°", 0, true);
        assertEquals("5", direction.text(input(355, Map.of("offset", 10.0))));
        assertEquals("355", direction.text(input(5, Map.of("offset", -10.0))));
        assertEquals("270", direction.text(input(-90, Map.of())));
        assertEquals("0", direction.text(input(359.7, Map.of())));
        assertEquals("359.7", direction.text(input(359.7, Map.of("decimals", 1))));
        assertEquals("--", direction.text(input(Double.NaN, Map.of())));

        assertEquals("-73.5", new NumberReading("LONGITUDE", "°", 1).text(input(-73.5, Map.of())));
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
        assertEquals("170°  /  0°", new AttitudeReading().text(
                input(new Attitude(-170, 0), Map.of("rollOffset", -20.0))), "roll stays from -180 to 180");
    }

    @Test
    void correctsTheWantedAttitudeLikeTheRealOne() {
        StyleInput input = input(new Attitude(10, 5, 175, -4), Map.of("rollOffset", 10.0, "pitchMultiplier", 2.0));
        assertEquals(new Attitude(20, 10, -175, -8), AttitudeReading.attitude(input));
        assertFalse(AttitudeReading.attitude(input(new Attitude(10, 5), Map.of("rollOffset", 10.0))).hasWanted());
    }

    @Test
    void showsTheDistanceOfATarget() {
        NumberReading reading = new NumberReading("WAYPOINT", "m", 0);
        assertEquals("250", reading.text(input(new Target(250, -30), Map.of())));
        assertEquals("820", reading.text(new StyleInput(new Target(250, -30), Map.of(), UnitSystem.IMPERIAL)));
        assertEquals("--", reading.text(input(null, Map.of())));
    }

    @Test
    void picturesHaveNoText() {
        PictureReading reading = new PictureReading("STICKS", Sticks.class);
        assertEquals("", reading.text(input(new Sticks(0, 0, 0, 0), Map.of())));
        assertEquals("--", reading.text(input(null, Map.of())));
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
    void textThatTheFontCannotShowUsesAnotherFont() {
        Lettering readable = Lettering.of("Bold", 20).spaced(0.06);
        assertEquals(readable.width("Скорость"), Lettering.label(20).width("Скорость"), 1e-3);
        assertNotEquals(readable.width("SPEED"), Lettering.label(20).width("SPEED"), 1e-3);
    }

    @Test
    void compassStepsDivideTheCircle() {
        NumberProperty every = new NumberProperty("every", "Every", 30.0, 5, 90, 5, Section.SCALE);
        for (double wanted = 5; wanted <= 90; wanted += 5) {
            for (double minimum : new double[]{0, 25, 70, 130, 200, 500}) {
                int step = Compass.step(input(0, Map.of("every", wanted)), every, minimum);
                assertEquals(0, 360 % step, wanted + " at least " + minimum + ": " + step);
            }
        }
        assertEquals(30, Compass.step(input(0, Map.of()), every, 30));
        assertEquals(60, Compass.step(input(0, Map.of()), every, 31));
    }

    @Test
    void namesCompassDirections() {
        assertEquals("N", Compass.name(360));
        assertEquals("NW", Compass.name(-45));
        assertEquals("15", Compass.name(375));
    }
}
