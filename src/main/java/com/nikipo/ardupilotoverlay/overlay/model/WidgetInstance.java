package com.nikipo.ardupilotoverlay.overlay.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.nikipo.ardupilotoverlay.telemetry.TelemetryCapability;

import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;

/** A widget placed on the video. */
public final class WidgetInstance {
    /** How much of a widget may leave the video. The rest stays visible, so it can be moved back. */
    private static final double MAX_HIDDEN = 0.75;

    private final String id;
    private final TelemetryCapability capability;
    private double x = .5;
    private double y = .5;
    private boolean visible = true;
    private boolean locked;
    private String style;
    private final Map<String, Object> properties = new TreeMap<>();

    @JsonCreator
    public WidgetInstance(@JsonProperty("id") String id,
                          @JsonProperty("capability") TelemetryCapability capability) {
        this.id = id;
        this.capability = capability;
    }

    public String getId() { return id; }
    public TelemetryCapability getCapability() { return capability; }

    /**
     * Position in the free space around the widget, 0 to 1, so layouts fit any video size.
     * Lower and higher values are partly outside the video.
     */
    public double getX() { return x; }
    public void setX(double value) { x = clamp(value); }
    public double getY() { return y; }
    public void setY(double value) { y = clamp(value); }

    public boolean isVisible() { return visible; }
    public void setVisible(boolean value) { visible = value; }
    public boolean isLocked() { return locked; }
    public void setLocked(boolean value) { locked = value; }

    /** Id of the chosen style, or null for the standard one. */
    public String getStyle() { return style; }
    public void setStyle(String style) { this.style = style; }

    /** The style properties the user changed, by key. */
    public Map<String, Object> getProperties() {
        return Collections.unmodifiableMap(properties);
    }

    public void setProperties(Map<String, Object> values) {
        properties.clear();
        values.forEach(this::setProperty);
    }

    /** A null value returns the property to its default. */
    public void setProperty(String key, Object value) {
        if (value == null) {
            properties.remove(key);
        } else {
            properties.put(key, value);
        }
    }

    /** Projects saved before styles existed kept unit, decimals, scale and offset here. */
    @JsonProperty("binding")
    private void setOldBinding(Map<String, Object> binding) {
        binding.forEach(properties::putIfAbsent);
    }

    private static double clamp(double value) {
        return Math.max(-MAX_HIDDEN, Math.min(1 + MAX_HIDDEN, value));
    }
}
