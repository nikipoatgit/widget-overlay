package com.nikipo.widgetoverlay.telemetry;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RouteTest {

    private final Telemetry telemetry = new Telemetry();

    @Test
    void measuresInMetersFromTheStart() {
        telemetry.addPosition(0, 60.0, 10.0);
        telemetry.addPosition(10_000_000, 60.001, 10.0);
        telemetry.addPosition(20_000_000, 60.001, 10.002);

        Route route = telemetry.getRoute();

        assertEquals(3, route.size());
        assertEquals(0, route.x(0));
        assertEquals(111.2, route.y(1), 0.1);
        assertEquals(111.2, route.x(2), 0.1, "a degree of longitude is half as long at 60 degrees north");
        assertEquals(111.2, route.maxX(), 0.1);
        assertEquals(0, route.minY());
        assertEquals(11.12, route.speed(0), 0.01);
    }

    @Test
    void crossesThe180thMeridian() {
        telemetry.addPosition(0, 0.001, 179.999);
        telemetry.addPosition(10_000_000, 0.001, -179.999);

        Route route = telemetry.getRoute();

        assertEquals(222.4, route.maxX() - route.minX(), 0.1);
        assertEquals(180, Math.abs(telemetry.longitude.sample(5_000_000)), 1e-9);
    }

    @Test
    void findsTheFlownPart() {
        telemetry.addPosition(1_000_000, 1.0, 1.0);
        telemetry.addPosition(2_000_000, 1.1, 1.0);
        telemetry.addPosition(3_000_000, 1.2, 1.0);
        Route route = telemetry.getRoute();

        assertEquals(0, route.pointsUntil(0));
        assertEquals(1, route.pointsUntil(1_000_000));
        assertEquals(2, route.pointsUntil(2_999_999));
        assertEquals(3, route.pointsUntil(9_000_000));
    }

    @Test
    void ignoresPositionsWithoutAFix() {
        telemetry.addPosition(0, 0.0, 0.0);
        assertFalse(telemetry.hasCapability(TelemetryCapability.MAP));
        assertNull(telemetry.getRoute());

        telemetry.addPosition(1, 50.0, 8.0);
        assertTrue(telemetry.hasCapability(TelemetryCapability.MAP));
        assertTrue(telemetry.hasCapability(TelemetryCapability.POSITION));
        assertEquals(1, telemetry.getRoute().size());
    }

    @Test
    void needsBothCoordinates() {
        telemetry.addPosition(0, 50.0, null);
        assertTrue(telemetry.hasCapability(TelemetryCapability.LATITUDE));
        assertFalse(telemetry.hasCapability(TelemetryCapability.POSITION));
        assertNull(telemetry.getRoute());
    }

    @Test
    void simplifiesLongAndMotionlessFlights() {
        for (int i = 0; i < 50_000; i++) {
            telemetry.addPosition(i, 50 + Math.sin(i / 50.0) / 100, 8 + i / 1e6);
        }
        assertTrue(telemetry.getRoute().size() <= 1500);
        assertTrue(telemetry.getRoute().size() > 300);

        Telemetry parked = new Telemetry();
        for (int i = 0; i < 100; i++) {
            parked.addPosition(i, 50.0, 8.0);
        }
        assertEquals(1, parked.getRoute().size());
    }

    @Test
    void putsWaypointsOnTheSameMap() {
        telemetry.addPosition(0, 60.0, 10.0);
        telemetry.addPosition(10_000_000, 60.001, 10.0);
        assertEquals(List.of(), telemetry.getRoute().waypoints());

        telemetry.setWaypoints(List.of(new Waypoint(3, 60.002, 10.002)));

        Route route = telemetry.getRoute();
        assertEquals(3, route.waypoints().getFirst().number());
        assertEquals(111.2, route.waypoints().getFirst().x(), 0.1);
        assertEquals(222.4, route.waypoints().getFirst().y(), 0.1);
        assertEquals(111.2, route.maxY(), 0.1, "only the path counts");
    }
}
