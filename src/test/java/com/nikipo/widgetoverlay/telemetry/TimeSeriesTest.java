package com.nikipo.widgetoverlay.telemetry;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TimeSeriesTest {

    private static ContinuousTimeSeries<Float> series(Interpolation interpolation, float first, float second) {
        ContinuousTimeSeries<Float> series = new ContinuousTimeSeries<>(interpolation);
        series.add(100, first);
        series.add(200, second);
        return series;
    }

    @Test
    void linearInterpolatesBetweenSamples() {
        assertEquals(12.5, series(Interpolation.LINEAR, 10, 20).sample(125), 1e-6);
    }

    @Test
    void noneHoldsThePreviousSample() {
        assertEquals(10, series(Interpolation.NONE, 10, 20).sample(199), 1e-6);
    }

    @Test
    void angleTakesTheShortestWayThroughNorth() {
        assertEquals(355, series(Interpolation.ANGLE, 350, 10).sample(125), 1e-6);
        assertEquals(5, series(Interpolation.ANGLE, 350, 10).sample(175), 1e-6);
        assertEquals(5, series(Interpolation.ANGLE, 10, 350).sample(125), 1e-6);
    }

    @Test
    void angleIsAlwaysBetween0And360() {
        ContinuousTimeSeries<Float> west = series(Interpolation.ANGLE, -90, -90);
        for (long timeUs : new long[]{0, 100, 133, 200, 300}) {
            assertEquals(270, west.sample(timeUs), 1e-6, "at " + timeUs);
        }
        assertEquals(0, series(Interpolation.ANGLE, -10, 10).sample(150), 1e-6);
    }

    @Test
    void signedAngleTakesTheShortestWayThrough180() {
        assertEquals(175, series(Interpolation.SIGNED_ANGLE, 170, -170).sample(125), 1e-6);
        assertEquals(180, Math.abs(series(Interpolation.SIGNED_ANGLE, 170, -170).sample(150)), 1e-6);
        assertEquals(-175, series(Interpolation.SIGNED_ANGLE, 170, -170).sample(175), 1e-6);
        assertEquals(-7.5, series(Interpolation.SIGNED_ANGLE, -10, -5).sample(150), 1e-6);
        assertEquals(0, series(Interpolation.SIGNED_ANGLE, -10, 10).sample(150), 1e-6);
    }

    @Test
    void holdsTheNearestValueOutsideTheRecording() {
        assertEquals(10, series(Interpolation.LINEAR, 10, 20).sample(0), 1e-6);
        assertEquals(20, series(Interpolation.LINEAR, 10, 20).sample(10_000), 1e-6);
    }

    @Test
    void canSampleBackwardsAfterMovingForward() {
        DiscreteTimeSeries<String> modes = new DiscreteTimeSeries<>();
        modes.add(100, "MANUAL");
        modes.add(200, "AUTO");
        modes.add(300, "RTL");

        assertEquals("RTL", modes.sample(350));
        assertEquals("MANUAL", modes.sample(150));
        assertEquals("AUTO", modes.sample(200));
    }

    @Test
    void emptySeriesCannotBeSampled() {
        assertThrows(IllegalStateException.class, () -> new DiscreteTimeSeries<String>().sample(0));
    }
}
