package com.nikipo.ardupilotoverlay.overlay.style;

import com.nikipo.ardupilotoverlay.overlay.model.UnitSystem;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Scales and their numbers. */
class LimitsTest {

    private final Limits speed = limits("m/s", 0, 40);
    private final Limits climb = limits("m/s", -10, 10);

    private static Limits limits(String unit, double min, double max) {
        return new Limits(new Subject(Subject.Kind.RANGE, new NumberReading("LABEL", unit, 1), Icon.SPEED, false,
                min, max, 10));
    }

    private static StyleInput input(UnitSystem units, Map<String, Object> properties) {
        return new StyleInput(null, properties, units);
    }

    @Test
    void usualEndsFollowTheUnitButChosenOnesDoNot() {
        assertEquals("40", speed.numberAt(input(UnitSystem.METRIC, Map.of()), 1));
        assertEquals("80", speed.numberAt(input(UnitSystem.IMPERIAL, Map.of()), 1));
        assertEquals("50", speed.numberAt(input(UnitSystem.IMPERIAL, Map.of("max", 50)), 1));
    }

    @Test
    void onlyTheSideOfTheValueIsReached() {
        StyleInput usual = input(UnitSystem.METRIC, Map.of());
        assertEquals(0.5, climb.reach(usual, 5, true));
        assertEquals(0, climb.reach(usual, 5, false));
        assertEquals(0.6, climb.reach(usual, -6, false), 1e-9);
        assertEquals(0, climb.reach(usual, Double.NaN, true));
        assertEquals(0, climb.reach(input(UnitSystem.METRIC, Map.of("min", 2)), 5, false));
    }

    @Test
    void numbersHaveDecimalsOnlyWhenNeeded() {
        assertEquals("20", Limits.number(20));
        assertEquals("2.5", Limits.number(2.5));
        assertEquals("10.58", Limits.number(10.575000001));
    }

    @Test
    void compassStepsDivideTheCircle() {
        NumberProperty step = new NumberProperty("step", "Step", 15.0, 5, 90, 5, Section.SCALE);
        for (int wanted = 5; wanted <= 90; wanted += 5) {
            assertEquals(0, 360 % Compass.step(input(UnitSystem.METRIC, Map.of("step", wanted)), step));
        }
        assertEquals(15, Compass.step(input(UnitSystem.METRIC, Map.of()), step));
    }
}
