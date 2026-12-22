package com.nikipo.ardupilotoverlay.overlay.view;

import com.nikipo.ardupilotoverlay.overlay.model.OverlayDocument;
import com.nikipo.ardupilotoverlay.overlay.model.WidgetInstance;
import com.nikipo.ardupilotoverlay.overlay.widget.WidgetRegistry;
import com.nikipo.ardupilotoverlay.overlay.widget.WidgetType;
import com.nikipo.ardupilotoverlay.telemetry.Telemetry;
import com.nikipo.ardupilotoverlay.videoplayer.Player;
import javafx.animation.AnimationTimer;

/** Keeps the widgets showing the telemetry that belongs to the player's current time. */
final class TelemetrySynchronizer extends AnimationTimer {
    private final Telemetry telemetry;
    private final Player player;
    private final OverlayDocument document;
    private final OverlayCanvas canvas;
    private final WidgetRegistry registry;

    TelemetrySynchronizer(Telemetry telemetry, Player player, OverlayDocument document,
                          OverlayCanvas canvas, WidgetRegistry registry) {
        this.telemetry = telemetry;
        this.player = player;
        this.document = document;
        this.canvas = canvas;
        this.registry = registry;
    }

    @Override
    public void handle(long now) {
        for (WidgetInstance widget : document.getWidgets()) {
            canvas.setValue(widget, currentValue(registry.get(widget.getCapability())));
        }
    }

    Object currentValue(WidgetType type) {
        return type.sample(telemetry, telemetry.getStartTimeUs()
                + Math.round(player.getCurrentTime() * 1_000_000)
                + document.getSyncOffsetMs() * 1000);
    }
}
