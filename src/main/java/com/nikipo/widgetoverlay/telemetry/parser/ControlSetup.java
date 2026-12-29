package com.nikipo.widgetoverlay.telemetry.parser;

import com.nikipo.widgetoverlay.telemetry.ContinuousTimeSeries;
import com.nikipo.widgetoverlay.telemetry.Telemetry;
import com.nikipo.widgetoverlay.telemetry.TelemetryCapability;
import com.nikipo.widgetoverlay.telemetry.TimedValue;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * What the parameters of the autopilot say about its channels. Logs can have the parameters after
 * the first values of the channels, so the sticks are calculated at the end.
 */
final class ControlSetup {

    /** The numbers are those of SERVOn_FUNCTION in ArduPilot. */
    private static final Map<Integer, String> OUTPUTS = Map.ofEntries(
            Map.entry(2, "Flap"), Map.entry(3, "Flap"), Map.entry(4, "Aileron"), Map.entry(19, "Elevator"),
            Map.entry(21, "Rudder"), Map.entry(33, "Motor 1"), Map.entry(34, "Motor 2"), Map.entry(35, "Motor 3"),
            Map.entry(36, "Motor 4"), Map.entry(37, "Motor 5"), Map.entry(38, "Motor 6"), Map.entry(39, "Motor 7"),
            Map.entry(40, "Motor 8"), Map.entry(70, "Throttle"), Map.entry(73, "Throttle L"),
            Map.entry(74, "Throttle R"), Map.entry(77, "Elevon L"), Map.entry(78, "Elevon R"),
            Map.entry(79, "V-tail L"), Map.entry(80, "V-tail R"));

    private final Map<String, Float> parameters = new HashMap<>();

    void parameter(String name, float value) {
        parameters.put(name, value);
    }

    /** Names the channels and adds the sticks. */
    void addTo(Telemetry t) {
        for (int number : t.servoOutputs.used().keySet()) {
            String name = OUTPUTS.get((int) get("SERVO" + number + "_FUNCTION", 0));
            if (name != null) {
                t.servoOutputs.name(number, name);
            }
        }
        addStick(t, "Roll", 1, t.stickRoll);
        addStick(t, "Pitch", 2, t.stickPitch);
        addStick(t, "Throttle", 3, t.stickThrottle);
        addStick(t, "Yaw", 4, t.stickYaw);
    }

    private void addStick(Telemetry t, String name, int usualChannel, ContinuousTimeSeries<Float> stick) {
        int channel = (int) get("RCMAP_" + name.toUpperCase(Locale.ROOT), usualChannel);
        ContinuousTimeSeries<Integer> pulses = t.rcChannels.used().get(channel);
        if (pulses == null) {
            return;
        }
        t.rcChannels.name(channel, name);
        String prefix = "RC" + channel + "_";
        double min = get(prefix + "MIN", 1100);
        double max = get(prefix + "MAX", 1900);
        // The throttle has no middle position to return to.
        double middle = stick == t.stickThrottle ? (min + max) / 2 : get(prefix + "TRIM", 1500);
        int sign = get(prefix + "REVERSED", 0) == 1 ? -1 : 1;
        for (TimedValue<Integer> pulse : pulses.getBuffer()) {
            double way = pulse.value() < middle ? middle - min : max - middle;
            float position = pulse.value() == 0 ? Float.NaN
                    : way <= 0 ? 0 : (float) Math.clamp(sign * (pulse.value() - middle) / way, -1, 1);
            t.addExtra(TelemetryCapability.RC_STICKS, stick, pulse.timeUs(), position);
        }
    }

    private float get(String name, float usual) {
        return parameters.getOrDefault(name, usual);
    }
}
