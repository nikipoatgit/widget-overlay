package com.nikipo.widgetoverlay.telemetry.parser;

import com.nikipo.widgetoverlay.telemetry.ContinuousTimeSeries;
import com.nikipo.widgetoverlay.telemetry.Interpolation;
import com.nikipo.widgetoverlay.telemetry.Telemetry;
import com.nikipo.widgetoverlay.telemetry.TelemetryCapability;
import com.nikipo.widgetoverlay.telemetry.TimedValue;

/** Collects angle of attack and sideslip, which mean nothing as long as the aircraft is hardly moving. */
final class FlowAngles {

    private static final double SLOWEST_AIRSPEED = 5;

    private final ContinuousTimeSeries<Float> attack = new ContinuousTimeSeries<>(Interpolation.LINEAR);
    private final ContinuousTimeSeries<Float> sideslip = new ContinuousTimeSeries<>(Interpolation.LINEAR);

    void add(long timeUs, Float attackDegrees, Float sideslipDegrees) {
        if (attackDegrees != null && sideslipDegrees != null) {
            attack.add(timeUs, attackDegrees);
            sideslip.add(timeUs, sideslipDegrees);
        }
    }

    /** Needs the airspeed. */
    void addTo(Telemetry t) {
        t.addExtra(TelemetryCapability.ANGLE_OF_ATTACK, t.angleOfAttack, inFlight(t, attack));
        t.addExtra(TelemetryCapability.SIDESLIP, t.sideslip, inFlight(t, sideslip));
    }

    private static ContinuousTimeSeries<Float> inFlight(Telemetry t, ContinuousTimeSeries<Float> angles) {
        ContinuousTimeSeries<Float> known = new ContinuousTimeSeries<>(Interpolation.LINEAR);
        for (TimedValue<Float> angle : angles.getBuffer()) {
            boolean slow = !t.airSpeed.isEmpty() && t.airSpeed.sample(angle.timeUs()) < SLOWEST_AIRSPEED;
            known.add(angle.timeUs(), slow ? Float.NaN : angle.value());
        }
        return known;
    }
}
