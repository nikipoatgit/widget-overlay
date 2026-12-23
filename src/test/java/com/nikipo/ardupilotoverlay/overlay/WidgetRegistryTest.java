package com.nikipo.ardupilotoverlay.overlay;

import com.nikipo.ardupilotoverlay.overlay.widget.Attitude;
import com.nikipo.ardupilotoverlay.telemetry.Home;
import com.nikipo.ardupilotoverlay.telemetry.Telemetry;
import com.nikipo.ardupilotoverlay.telemetry.TelemetryCapability;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class WidgetRegistryTest {

    private final WidgetRegistry registry = new WidgetRegistry();

    @Test
    void everyCapabilityHasAWidgetThatHandlesMissingData() {
        for (TelemetryCapability capability : TelemetryCapability.values()) {
            assertNull(registry.get(capability).sample(new Telemetry(), 0), capability.name());
        }
    }

    @Test
    void offersOnlyWidgetsWithData() {
        Telemetry telemetry = new Telemetry();
        telemetry.add(TelemetryCapability.ALTITUDE, telemetry.altitude, 0, 120f);

        assertEquals(List.of(registry.get(TelemetryCapability.ALTITUDE)), registry.available(telemetry));
        assertEquals(120.0, registry.get(TelemetryCapability.ALTITUDE).sample(telemetry, 0));
    }

    @Test
    void combinesValuesFromSeveralChannels() {
        Telemetry telemetry = new Telemetry();
        telemetry.add(TelemetryCapability.ROLL_PITCH, telemetry.roll, 0, 12f);
        telemetry.add(TelemetryCapability.ROLL_PITCH, telemetry.pitch, 0, -4f);
        telemetry.add(TelemetryCapability.ARMED, telemetry.armed, 0, true);
        telemetry.add(TelemetryCapability.GPS, telemetry.gpsFix, 0, 6);
        telemetry.setHome(new Home(0, 0, 0));
        telemetry.add(TelemetryCapability.LATITUDE, telemetry.latitude, 0, 0.0);
        telemetry.add(TelemetryCapability.LONGITUDE, telemetry.longitude, 0, 1.0);

        assertEquals(new Attitude(12, -4), registry.get(TelemetryCapability.ROLL_PITCH).sample(telemetry, 0));
        assertEquals("ARMED", registry.get(TelemetryCapability.ARMED).sample(telemetry, 0));
        assertEquals("RTK FIXED", registry.get(TelemetryCapability.GPS).sample(telemetry, 0));
        // One degree of longitude at the equator is about 111.2 km.
        assertEquals(111_195, (double) registry.get(TelemetryCapability.HOME).sample(telemetry, 0), 1);
    }
}
