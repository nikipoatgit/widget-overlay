package com.nikipo.widgetoverlay.overlay.widget;

import com.nikipo.widgetoverlay.overlay.WidgetRegistry;
import com.nikipo.widgetoverlay.overlay.model.LogSync;
import com.nikipo.widgetoverlay.overlay.model.OverlayDocument;
import com.nikipo.widgetoverlay.telemetry.Telemetry;
import com.nikipo.widgetoverlay.telemetry.TelemetryCapability;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WidgetTypeTest {

    @Test
    void writesAbbreviationsInCapitals() {
        WidgetRegistry registry = new WidgetRegistry();
        assertEquals("GPS", registry.get(TelemetryCapability.GPS).name());
        assertEquals("GPS Accuracy", registry.get(TelemetryCapability.GPS_ACCURACY).name());
        assertEquals("RSSI", registry.get(TelemetryCapability.RSSI).name());
        assertEquals("RC Sticks", registry.get(TelemetryCapability.RC_STICKS).name());
        assertEquals("Height Above Ground", registry.get(TelemetryCapability.HEIGHT_ABOVE_GROUND).name());
    }

    @Test
    void unknownStylesFallBackToTheStandardOne() {
        WidgetType type = new WidgetRegistry().get(TelemetryCapability.GROUND_SPEED);
        assertEquals("tape", type.style("tape").id());
        assertSame(type.styles().getFirst(), type.style(null));
        assertSame(type.styles().getFirst(), type.style("removed"));
        assertSame(type.styles().getFirst(), type.firstStyle(null));
    }

    @Test
    void readsTheLogAsItLiesOnTheVideo() {
        Telemetry telemetry = new Telemetry();
        // The log counts from 100 s, and the speed is the number of seconds into the log.
        for (int second = 0; second <= 60; second++) {
            telemetry.add(TelemetryCapability.GROUND_SPEED, telemetry.groundSpeed, (100 + second) * 1_000_000L,
                    (float) second);
        }
        WidgetType type = new WidgetRegistry().get(TelemetryCapability.GROUND_SPEED);
        OverlayDocument overlay = new OverlayDocument();
        assertEquals(7.0, type.sample(telemetry, overlay, 7));

        overlay.setSync(new LogSync(10, 2));
        assertEquals(30.0, type.sample(telemetry, overlay, 10));
        assertEquals(60.0, type.sample(telemetry, overlay, 50), "after the log");
        overlay.setSync(new LogSync(-10, 1));
        assertEquals(0.0, type.sample(telemetry, overlay, 5), "before the log");
    }
}
