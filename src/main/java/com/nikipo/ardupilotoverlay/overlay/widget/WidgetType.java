package com.nikipo.ardupilotoverlay.overlay.widget;

import com.nikipo.ardupilotoverlay.overlay.model.OverlayDocument;
import com.nikipo.ardupilotoverlay.telemetry.Telemetry;
import com.nikipo.ardupilotoverlay.telemetry.TelemetryCapability;

import java.util.List;
import java.util.Locale;
import java.util.function.BiFunction;

/**
 * Definition of a widget: which value it shows, where it belongs, and the styles it can be drawn in.
 *
 * @param x       default position, 0 (left edge) to 1 (right edge)
 * @param y       default position, 0 (top edge) to 1 (bottom edge)
 * @param sampler reads the value at a telemetry time, or null when there is none
 * @param styles  the first one is used for new widgets
 */
public record WidgetType(TelemetryCapability capability, double x, double y,
                         BiFunction<Telemetry, Long, Object> sampler, List<WidgetStyle> styles) {

    public Object sample(Telemetry telemetry, long timeUs) {
        return sampler.apply(telemetry, timeUs);
    }

    /** The value that belongs to a time of the video. */
    public Object sample(Telemetry telemetry, OverlayDocument overlay, double videoSeconds) {
        return sample(telemetry, telemetry.getStartTimeUs()
                + Math.round(videoSeconds * 1_000_000) + overlay.getSyncOffsetMs() * 1000);
    }

    /** The style with this id, or the standard one if it is null or unknown. */
    public WidgetStyle style(String id) {
        return styles.stream().filter(style -> style.id().equals(id)).findFirst().orElse(styles.getFirst());
    }

    /** The first style of a category. Null stands for all categories. */
    public WidgetStyle firstStyle(StyleCategory category) {
        return styles.stream().filter(style -> category == null || style.category() == category)
                .findFirst().orElse(styles.getFirst());
    }

    public String name() {
        if (capability == TelemetryCapability.GPS || capability == TelemetryCapability.RSSI) {
            return capability.name();
        }
        StringBuilder result = new StringBuilder();
        for (String word : capability.name().toLowerCase(Locale.ROOT).split("_", -1)) {
            if (!result.isEmpty()) {
                result.append(' ');
            }
            result.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return result.toString();
    }

}
