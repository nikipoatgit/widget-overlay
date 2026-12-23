package com.nikipo.widgetoverlay.overlay.widget;

import com.nikipo.widgetoverlay.overlay.WidgetRegistry;
import com.nikipo.widgetoverlay.telemetry.TelemetryCapability;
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
