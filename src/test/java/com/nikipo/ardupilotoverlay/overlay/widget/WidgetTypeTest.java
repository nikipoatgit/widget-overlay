package com.nikipo.ardupilotoverlay.overlay.widget;

import com.nikipo.ardupilotoverlay.overlay.WidgetRegistry;
import com.nikipo.ardupilotoverlay.telemetry.TelemetryCapability;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WidgetTypeTest {

    @Test
    void unknownStylesFallBackToTheStandardOne() {
        WidgetType type = new WidgetRegistry().get(TelemetryCapability.GROUND_SPEED);
        assertEquals("tape", type.style("tape").id());
        assertSame(type.styles().getFirst(), type.style(null));
        assertSame(type.styles().getFirst(), type.style("removed"));
        assertSame(type.styles().getFirst(), type.firstStyle(null));
    }
}
