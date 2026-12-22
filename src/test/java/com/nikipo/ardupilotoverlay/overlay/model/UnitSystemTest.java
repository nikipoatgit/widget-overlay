package com.nikipo.ardupilotoverlay.overlay.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class UnitSystemTest {

    @Test
    void imperialConvertsDistanceAndSpeedOnly() {
        assertEquals(328.084, UnitSystem.IMPERIAL.convert(100, " m"), 1e-3);
        assertEquals(" ft", UnitSystem.IMPERIAL.unitFor(" m"));
        assertEquals(22.369, UnitSystem.IMPERIAL.convert(10, " m/s"), 1e-3);
        assertEquals(" mph", UnitSystem.IMPERIAL.unitFor(" m/s"));
        assertEquals(12.6, UnitSystem.IMPERIAL.convert(12.6, " V"));
        assertEquals(" V", UnitSystem.IMPERIAL.unitFor(" V"));
    }

    @Test
    void scalesStayRoundInImperial() {
        assertEquals(80, UnitSystem.IMPERIAL.convertScale(40, "m/s"));
        assertEquals(1000, UnitSystem.IMPERIAL.convertScale(200, "m"));
        assertEquals(100, UnitSystem.IMPERIAL.convertScale(100, "%"));
        assertEquals(40, UnitSystem.METRIC.convertScale(40, "m/s"));
    }

    @Test
    void metricChangesNothing() {
        assertEquals(100, UnitSystem.METRIC.convert(100, " m"));
        assertEquals(" m", UnitSystem.METRIC.unitFor(" m"));
    }
}
