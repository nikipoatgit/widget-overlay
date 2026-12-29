package com.nikipo.widgetoverlay.overlay;

import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.stream.Stream;
import java.util.Set;
import java.util.HashSet;
import java.nio.file.Path;
import java.nio.file.Files;
import java.io.IOException;
import com.nikipo.widgetoverlay.overlay.widget.Channels;
import com.nikipo.widgetoverlay.overlay.widget.Channels.Channel;
import com.nikipo.widgetoverlay.overlay.widget.Sticks;
import com.nikipo.widgetoverlay.overlay.widget.Surfaces;
import com.nikipo.widgetoverlay.overlay.widget.Target;
import com.nikipo.widgetoverlay.overlay.widget.StyleCategory;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.nikipo.widgetoverlay.overlay.widget.Attitude;
import com.nikipo.widgetoverlay.telemetry.Home;
import com.nikipo.widgetoverlay.telemetry.Telemetry;
import com.nikipo.widgetoverlay.telemetry.TelemetryCapability;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
    void separatesWidgetsWithAndWithoutData() {
        Telemetry telemetry = new Telemetry();
        telemetry.add(TelemetryCapability.ALTITUDE, telemetry.altitude, 0, 120f);

        assertEquals(List.of(registry.get(TelemetryCapability.ALTITUDE)), registry.available(telemetry));
        assertEquals(TelemetryCapability.values().length - 1, registry.unavailable(telemetry).size());
        assertFalse(registry.unavailable(telemetry).contains(registry.get(TelemetryCapability.ALTITUDE)));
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

    @Test
    void readsTheControls() {
        Telemetry t = new Telemetry();
        t.addChannel(TelemetryCapability.RC_CHANNELS, 3, 0, 1200);
        t.addChannel(TelemetryCapability.RC_CHANNELS, 7, 0, 0);
        t.addChannel(TelemetryCapability.RC_CHANNELS, 7, 10, 1800);
        t.rcChannels.name(3, "Throttle");
        t.addExtra(TelemetryCapability.RC_STICKS, t.stickRoll, 0, 0.5f);
        t.addExtra(TelemetryCapability.CONTROL_SURFACES, t.flap, 0, 1f);

        assertEquals(new Channels(List.of(new Channel(3, "Throttle", 1200), new Channel(7, "CH 7", Double.NaN))),
                registry.get(TelemetryCapability.RC_CHANNELS).sample(t, 0));
        assertNull(registry.get(TelemetryCapability.SERVO_OUTPUTS).sample(t, 0));
        assertEquals(new Sticks(0.5, Double.NaN, Double.NaN, Double.NaN),
                registry.get(TelemetryCapability.RC_STICKS).sample(t, 0));
        assertEquals(new Surfaces(Double.NaN, Double.NaN, Double.NaN, 1),
                registry.get(TelemetryCapability.CONTROL_SURFACES).sample(t, 0));
    }

    @Test
    void measuresTheDirectionOfTheTargetFromTheNose() {
        Telemetry t = new Telemetry();
        t.add(TelemetryCapability.HEADING, t.heading, 0, 350f);
        for (int i = 0; i < 2; i++) {
            t.addExtra(TelemetryCapability.WAYPOINT, t.targetDistance, i * 10, i == 0 ? 80f : Float.NaN);
            t.addExtra(TelemetryCapability.WAYPOINT, t.targetBearing, i * 10, i == 0 ? 20f : Float.NaN);
        }
        assertEquals(new Target(80, 30), registry.get(TelemetryCapability.WAYPOINT).sample(t, 0));
        assertNull(registry.get(TelemetryCapability.WAYPOINT).sample(t, 10));
    }

    @Test
    void theHorizonKnowsTheWantedAttitude() {
        Telemetry t = new Telemetry();
        t.add(TelemetryCapability.ROLL_PITCH, t.roll, 0, 1f);
        t.add(TelemetryCapability.ROLL_PITCH, t.pitch, 0, 2f);
        t.wantedRoll.add(0, 3f);
        t.wantedPitch.add(0, 4f);
        assertEquals(new Attitude(1, 2, 3, 4), registry.get(TelemetryCapability.ROLL_PITCH).sample(t, 0));
    }

    @Test
    void theGalleryShowsEveryWidgetFileForAllItsKinds() throws IOException {
        ObjectMapper mapper = new ObjectMapper();
        JsonNode gallery = mapper.readTree(Path.of("src", "main", "resources", "gallery.json").toFile()).path("kinds");
        try (Stream<Path> files = Files.list(Path.of("src", "main", "resources", "widgets"))) {
            for (Path file : files.toList()) {
                JsonNode widget = mapper.readTree(file.toFile());
                Set<String> shown = new HashSet<>();
                gallery.fields().forEachRemaining(kind -> kind.getValue().forEach(id -> {
                    if (id.equals(widget.path("id"))) {
                        assertTrue(shown.add(kind.getKey()), id + " is twice in " + kind.getKey());
                    }
                }));
                Set<String> suited = new HashSet<>();
                widget.path("kinds").forEach(kind -> suited.add(kind.asText()));
                assertEquals(suited, shown, file.toString());
            }
        }
    }

    @Test
    void someWidgetsStartWithAnotherStyleOfACategory() {
        assertEquals("hudTape", registry.get(TelemetryCapability.GROUND_SPEED).firstStyle(StyleCategory.HUD).id());
        assertEquals("hudBracket", registry.get(TelemetryCapability.WIND_SPEED).firstStyle(StyleCategory.HUD).id());
    }
}
