package com.nikipo.widgetoverlay.telemetry.parser;

import com.nikipo.widgetoverlay.telemetry.Telemetry;
import com.nikipo.widgetoverlay.telemetry.TelemetryCapability;
import com.nikipo.widgetoverlay.telemetry.TimedValue;

import java.util.ArrayList;
import java.util.List;

/** Collects the messages of the autopilot and keeps those of the flight. */
final class MessageLog {

    private static final long SHOWN_US = 5_000_000;
    private static final long AFTER_DISARMING_US = 10_000_000;

    private final List<TimedValue<String>> messages = new ArrayList<>();

    /** @param part more than 0 if the text continues the one before, because long texts are sent in parts */
    void add(long timeUs, int part, String text) {
        if (part > 0 && !messages.isEmpty()) {
            TimedValue<String> start = messages.removeLast();
            messages.add(new TimedValue<>(start.timeUs(), start.value() + text));
        } else if (!text.isBlank()) {
            messages.add(new TimedValue<>(timeUs, text));
        }
    }

    /** Needs the armed state. Without it all messages are kept. */
    void addTo(Telemetry telemetry) {
        List<TimedValue<String>> kept = messages.stream()
                .filter(message -> isInFlight(telemetry, message.timeUs())).toList();
        if (kept.isEmpty()) {
            return;
        }
        // The first value of a series also holds before its time, so the first one must be empty.
        write(telemetry, Math.min(telemetry.getStartTimeUs(), kept.getFirst().timeUs() - 1), "");
        for (int i = 0; i < kept.size(); i++) {
            TimedValue<String> message = kept.get(i);
            write(telemetry, message.timeUs(), message.value());
            long end = message.timeUs() + SHOWN_US;
            if (i + 1 == kept.size() || kept.get(i + 1).timeUs() > end) {
                write(telemetry, end, "");
            }
        }
    }

    private static boolean isInFlight(Telemetry telemetry, long timeUs) {
        List<TimedValue<Boolean>> states = telemetry.armed.getBuffer();
        if (states.stream().noneMatch(TimedValue::value) || telemetry.armed.sample(timeUs)) {
            return true;
        }
        boolean armedBefore = false;
        for (TimedValue<Boolean> state : states) {
            if (armedBefore && !state.value() && state.timeUs() <= timeUs
                    && timeUs <= state.timeUs() + AFTER_DISARMING_US) {
                return true;
            }
            armedBefore = state.value();
        }
        return false;
    }

    private static void write(Telemetry telemetry, long timeUs, String text) {
        telemetry.addExtra(TelemetryCapability.MESSAGE, telemetry.message, timeUs, text);
    }
}
