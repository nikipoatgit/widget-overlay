package com.nikipo.ardupilotoverlay.overlay.widget;

import com.nikipo.ardupilotoverlay.overlay.WidgetRegistry;
import com.nikipo.ardupilotoverlay.overlay.model.WidgetInstance;
import com.nikipo.ardupilotoverlay.telemetry.TelemetryCapability;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class WidgetPlacerTest {

    private static final WidgetStyle.Size SIZE = new WidgetStyle.Size(240, 110);

    private final WidgetRegistry registry = new WidgetRegistry();
    private final List<WidgetInstance> placed = new ArrayList<>();

    private WidgetInstance add(TelemetryCapability capability, double width, double height) {
        WidgetInstance widget = new WidgetInstance("w" + placed.size(), capability);
        WidgetPlacer.place(widget, registry.get(capability), placed, other -> SIZE, width, height);
        placed.add(widget);
        return widget;
    }

    @Test
    void usesTheUsualPositions() {
        assertEquals(0.5, add(TelemetryCapability.ROLL_PITCH, 1920, 1080).getX());
        assertTrue(add(TelemetryCapability.GROUND_SPEED, 1920, 1080).getX() < 0.1);
        assertTrue(add(TelemetryCapability.RELATIVE_ALTITUDE, 1920, 1080).getX() > 0.9);
        assertTrue(add(TelemetryCapability.HEADING, 1920, 1080).getY() < 0.1);
    }

    @Test
    void widgetsInACornerLineUpInARow() {
        WidgetInstance mode = add(TelemetryCapability.FLIGHT_MODE, 1920, 1080);
        WidgetInstance armed = add(TelemetryCapability.ARMED, 1920, 1080);
        assertEquals(mode.getY(), armed.getY());
        assertTrue(armed.getX() > mode.getX());
    }

    @Test
    void widgetsInTheMiddleMoveToEitherSide() {
        WidgetInstance position = add(TelemetryCapability.POSITION, 1920, 1080);
        placed.clear();
        WidgetInstance neighbour = new WidgetInstance("n", TelemetryCapability.MAP);
        neighbour.setX(0.6);
        neighbour.setY(position.getY());
        placed.add(neighbour);
        WidgetInstance moved = add(TelemetryCapability.POSITION, 1920, 1080);
        assertEquals(position.getY(), moved.getY());
        assertTrue(moved.getX() < 0.5);
    }

    @Test
    void ignoresALargeHudInTheBackground() {
        WidgetInstance hud = new WidgetInstance("hud", TelemetryCapability.ROLL_PITCH);
        WidgetInstance first = new WidgetInstance("a", TelemetryCapability.GPS);
        WidgetInstance second = new WidgetInstance("b", TelemetryCapability.SATELLITES);
        List<WidgetInstance> others = new ArrayList<>(List.of(hud));
        for (WidgetInstance widget : List.of(first, second)) {
            WidgetPlacer.place(widget, registry.get(widget.getCapability()), others,
                    other -> other == hud ? new WidgetStyle.Size(1920, 1080) : SIZE, 1920, 1080);
            others.add(widget);
        }
        assertEquals(first.getY(), second.getY());
        assertTrue(second.getX() < first.getX());
    }

    @ParameterizedTest
    @CsvSource({"1920, 1080", "1080, 1920"})
    void allWidgetsFitWithoutOverlapping(double width, double height) {
        List<Rectangle2D> areas = new ArrayList<>();
        for (TelemetryCapability capability : TelemetryCapability.values()) {
            WidgetInstance widget = add(capability, width, height);
            Rectangle2D area = new Rectangle2D.Double(widget.getX() * (width - SIZE.width()),
                    widget.getY() * (height - SIZE.height()), SIZE.width(), SIZE.height());
            assertTrue(areas.stream().noneMatch(area::intersects), capability.name());
            areas.add(area);
        }
    }
}
