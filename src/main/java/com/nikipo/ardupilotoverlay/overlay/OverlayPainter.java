package com.nikipo.ardupilotoverlay.overlay;

import com.nikipo.ardupilotoverlay.overlay.model.OverlayDocument;
import com.nikipo.ardupilotoverlay.overlay.model.WidgetInstance;
import com.nikipo.ardupilotoverlay.overlay.widget.Placement;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.WidgetRenderer;
import com.nikipo.ardupilotoverlay.overlay.widget.WidgetStyle;
import com.nikipo.ardupilotoverlay.overlay.widget.WidgetType;
import com.nikipo.ardupilotoverlay.telemetry.Telemetry;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Draws all visible widgets of an overlay onto pictures of one size. The editor shows the same with JavaFX. */
public final class OverlayPainter {

    /** Everything that affects the picture of a widget. */
    private record Content(WidgetInstance widget, WidgetStyle style, StyleInput input) {
    }

    private record Drawing(Content content, BufferedImage image) {
    }

    private final OverlayDocument overlay;
    private final Telemetry telemetry;
    private final int width;
    private final int height;
    private final WidgetRegistry registry = new WidgetRegistry();
    /** Many widgets stay the same for a while. */
    private final Map<String, Drawing> drawings = new ConcurrentHashMap<>();

    public OverlayPainter(OverlayDocument overlay, Telemetry telemetry, int width, int height) {
        this.overlay = overlay;
        this.telemetry = telemetry;
        this.width = width;
        this.height = height;
    }

    public void paint(Graphics2D g, double videoSeconds) {
        // Reading telemetry is not thread-safe, but drawing is.
        List<Content> contents = overlay.getWidgets().reversed().stream()
                .filter(WidgetInstance::isVisible).map(widget -> content(widget, videoSeconds)).toList();
        contents.parallelStream().forEach(content -> drawings.compute(content.widget().getId(),
                (id, drawing) -> drawing != null && drawing.content().equals(content) ? drawing
                        : new Drawing(content,
                                WidgetRenderer.render(content.style(), content.input(), width, height))));
        for (Content content : contents) {
            BufferedImage image = drawings.get(content.widget().getId()).image();
            g.drawImage(image,
                    (int) Math.round(Placement.start(content.widget().getX(), image.getWidth(), width)),
                    (int) Math.round(Placement.start(content.widget().getY(), image.getHeight(), height)), null);
        }
    }

    private Content content(WidgetInstance widget, double videoSeconds) {
        WidgetType type = registry.get(widget.getCapability());
        return new Content(widget, type.style(widget.getStyle()), new StyleInput(
                type.sample(telemetry, overlay, videoSeconds), widget.getProperties(), overlay.getUnitSystem()));
    }
}
