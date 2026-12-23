package com.nikipo.ardupilotoverlay.overlay.widget;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlacementTest {

    @Test
    void movesThroughTheFreeSpaceAndBeyond() {
        assertEquals(0, Placement.start(0, 200, 1000));
        assertEquals(400, Placement.start(0.5, 200, 1000));
        assertEquals(800, Placement.start(1, 200, 1000));
        assertEquals(-100, Placement.start(-0.5, 200, 1000), "half hidden");
        assertEquals(900, Placement.start(1.5, 200, 1000), "half hidden");
    }

    @Test
    void keepsLargeWidgetsInTheMiddle() {
        assertEquals(0, Placement.start(0.5, 1000, 1000));
        assertEquals(-100, Placement.start(0.5, 1200, 1000));
    }

    /** Smaller than the video, as large as the video, and larger because it is rotated. */
    @ParameterizedTest
    @ValueSource(doubles = {200, 1000, 1300, 2500})
    void convertsBothWaysAndNeverHidesTheWholeWidget(double size) {
        double previous = Double.NEGATIVE_INFINITY;
        for (double position = -0.75; position <= 1.75; position += 0.125) {
            double start = Placement.start(position, size, 1000);
            assertTrue(start >= previous, "moves in one direction");
            assertTrue(start + size >= 50 && start <= 950, "still visible");
            assertEquals(start, Placement.start(Placement.position(start, size, 1000), size, 1000), 1e-9);
            previous = start;
        }
    }
}
