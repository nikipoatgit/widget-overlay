package com.nikipo.ardupilotoverlay.overlay.editor;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class SnapperTest {

    private final Snapper snapper = new Snapper();

    @Test
    void stopsAtTheEdgesAndTheMiddle() {
        snapper.addBox(0, 1000);

        assertEquals(new Snapper.Snap(0, 0), snapper.snap(-5, 200, 8));
        assertEquals(new Snapper.Snap(800, 1000), snapper.snap(806, 200, 8));
        assertEquals(new Snapper.Snap(400, 500), snapper.snap(395, 200, 8));
    }

    @Test
    void movesFreelyAwayFromLines() {
        assertNull(snapper.snap(0, 200, 8), "nothing to snap to");
        snapper.addBox(0, 1000);
        assertNull(snapper.snap(20, 200, 8));
        assertNull(snapper.snap(-100, 200, 8), "half outside the video");
    }

    @Test
    void choosesTheNearestLine() {
        snapper.addEdge(100);
        snapper.addEdge(107);
        assertEquals(new Snapper.Snap(107, 107), snapper.snap(105, 50, 8));
    }

    @Test
    void anglesStopOnlyCloseToRightAngles() {
        assertEquals(90, Snapper.snapAngle(86));
        assertEquals(-180, Snapper.snapAngle(-176));
        assertEquals(0, Snapper.snapAngle(-5));
        assertEquals(45, Snapper.snapAngle(45));
    }
}
