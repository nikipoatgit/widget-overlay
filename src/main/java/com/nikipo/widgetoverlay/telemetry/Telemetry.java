package com.nikipo.widgetoverlay.telemetry;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;

public class Telemetry {

    private final EnumSet<TelemetryCapability> capabilities = EnumSet.noneOf(TelemetryCapability.class);

    // Inverted flight passes from 180 to -180, which must not turn the horizon upright in between.
    public final ContinuousTimeSeries<Float> roll = new ContinuousTimeSeries<>(Interpolation.SIGNED_ANGLE);
    public final ContinuousTimeSeries<Float> pitch = new ContinuousTimeSeries<>(Interpolation.LINEAR);
    // Headings must wrap through 0/360 rather than interpolate across a full turn.
    public final ContinuousTimeSeries<Float> heading = new ContinuousTimeSeries<>(Interpolation.ANGLE);

    public final ContinuousTimeSeries<Double> latitude = new ContinuousTimeSeries<>(Interpolation.LINEAR);
    public final ContinuousTimeSeries<Double> longitude = new ContinuousTimeSeries<>(Interpolation.SIGNED_ANGLE);

    public final ContinuousTimeSeries<Float> altitude = new ContinuousTimeSeries<>(Interpolation.LINEAR);
    public final ContinuousTimeSeries<Float> relativeAltitude = new ContinuousTimeSeries<>(Interpolation.LINEAR);

    public final ContinuousTimeSeries<Float> groundSpeed = new ContinuousTimeSeries<>(Interpolation.LINEAR);
    public final ContinuousTimeSeries<Float> airSpeed = new ContinuousTimeSeries<>(Interpolation.LINEAR);
    public final ContinuousTimeSeries<Float> verticalSpeed = new ContinuousTimeSeries<>(Interpolation.LINEAR);
    public final ContinuousTimeSeries<Float> climbRate = new ContinuousTimeSeries<>(Interpolation.LINEAR);

    public final ContinuousTimeSeries<Float> batteryVoltage = new ContinuousTimeSeries<>(Interpolation.LINEAR);
    public final ContinuousTimeSeries<Float> batteryCurrent = new ContinuousTimeSeries<>(Interpolation.LINEAR);
    public final ContinuousTimeSeries<Integer> batteryRemaining = new ContinuousTimeSeries<>(Interpolation.NONE);

    public final ContinuousTimeSeries<Integer> satellites = new ContinuousTimeSeries<>(Interpolation.NONE);
    public final ContinuousTimeSeries<Integer> gpsFix = new ContinuousTimeSeries<>(Interpolation.NONE);

    public final ContinuousTimeSeries<Integer> rssi = new ContinuousTimeSeries<>(Interpolation.NONE);

    public final ContinuousTimeSeries<Float> windSpeed = new ContinuousTimeSeries<>(Interpolation.LINEAR);
    public final ContinuousTimeSeries<Float> windDirection = new ContinuousTimeSeries<>(Interpolation.ANGLE);

    public final DiscreteTimeSeries<Boolean> armed = new DiscreteTimeSeries<>();
    public final DiscreteTimeSeries<String> flightMode = new DiscreteTimeSeries<>();

    private Home home;
    private Route route;
    private long startTimeUs = Long.MAX_VALUE;
    private long endTimeUs = Long.MIN_VALUE;

    /** Records a sample and marks the channel as available. Missing values are ignored. */
    public <T> void add(TelemetryCapability capability, TimeSeries<T, ?> series, long timeUs, T value) {
        if (value != null) {
            series.add(timeUs, value);
            capabilities.add(capability);
            route = null;
            startTimeUs = Math.min(startTimeUs, timeUs);
            endTimeUs = Math.max(endTimeUs, timeUs);
        }
    }

    /** Records a position. Receivers report 0, 0 as long as they do not know where they are. */
    public void addPosition(long timeUs, Double latitudeDegrees, Double longitudeDegrees) {
        if (latitudeDegrees != null && latitudeDegrees == 0 && longitudeDegrees != null && longitudeDegrees == 0) {
            return;
        }
        add(TelemetryCapability.LATITUDE, latitude, timeUs, latitudeDegrees);
        add(TelemetryCapability.LONGITUDE, longitude, timeUs, longitudeDegrees);
    }

    /** The flown path, or null when the log has no positions. */
    public Route getRoute() {
        if (route == null && hasCapability(TelemetryCapability.POSITION)) {
            route = new Route(this);
        }
        return route;
    }

    /** Time of the first sample. Logs count from boot or from 1970, not from zero. */
    public long getStartTimeUs() {
        return startTimeUs > endTimeUs ? 0 : startTimeUs;
    }

    public double getDurationSeconds() {
        return startTimeUs > endTimeUs ? 0 : (endTimeUs - startTimeUs) / 1_000_000.0;
    }

    /** Moments that are easy to recognise in a video, in time order. */
    public List<TimedValue<String>> getEvents() {
        List<TimedValue<String>> events = new ArrayList<>();
        events.add(new TimedValue<>(getStartTimeUs(), "Log start"));
        Boolean previousArmed = null;
        for (TimedValue<Boolean> sample : armed.getBuffer()) {
            if (sample.timeUs() > getStartTimeUs() && !sample.value().equals(previousArmed)) {
                events.add(new TimedValue<>(sample.timeUs(), sample.value() ? "Armed" : "Disarmed"));
            }
            previousArmed = sample.value();
        }
        String previousMode = null;
        for (TimedValue<String> sample : flightMode.getBuffer()) {
            if (!sample.value().equals(previousMode)) {
                events.add(new TimedValue<>(sample.timeUs(), "Mode " + sample.value()));
                previousMode = sample.value();
            }
        }
        events.sort(Comparator.comparingLong(TimedValue::timeUs));
        return events;
    }

    public boolean hasCapability(TelemetryCapability capability) {
        return switch (capability) {
            case POSITION, MAP -> capabilities.contains(TelemetryCapability.LATITUDE)
                    && capabilities.contains(TelemetryCapability.LONGITUDE);
            default -> capabilities.contains(capability);
        };
    }

    /** The channels that were recorded. */
    public EnumSet<TelemetryCapability> getCapabilities() {
        return EnumSet.copyOf(capabilities);
    }

    public Home getHome() {
        return home;
    }

    public void setHome(Home home) {
        this.home = home;
        capabilities.add(TelemetryCapability.HOME);
    }

}