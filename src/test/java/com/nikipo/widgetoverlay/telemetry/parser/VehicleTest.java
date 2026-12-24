package com.nikipo.widgetoverlay.telemetry.parser;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class VehicleTest {

    @Test
    void namesTheNewerFlightModes() {
        assertEquals("LOITER_ALT_QLAND", Vehicle.PLANE.modeName(25));
        assertEquals("AUTOLAND", Vehicle.PLANE.modeName(26));
        assertEquals("GLIDE", Vehicle.PLANE.modeName(27));
        assertEquals("AUTO_RTL", Vehicle.COPTER.modeName(27));
        assertEquals("TURTLE", Vehicle.COPTER.modeName(28));
        assertEquals("SURFTRAK", Vehicle.SUB.modeName(21));
        assertEquals("GUIDED", Vehicle.TRACKER.modeName(4));
    }

    @Test
    void showsTheNumberOfAnUnknownMode() {
        assertEquals("MODE 99", Vehicle.COPTER.modeName(99));
    }
}
