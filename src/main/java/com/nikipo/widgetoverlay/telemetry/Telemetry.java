package com.nikipo.widgetoverlay.telemetry;

import java.util.EnumSet;
import java.util.List;

public class Telemetry {

    private final EnumSet<TelemetryCapability> capabilities = EnumSet.noneOf(TelemetryCapability.class);
    private final EnumSet<TelemetryCapability> estimated = EnumSet.noneOf(TelemetryCapability.class);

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

    /** Percent. */
    public final ContinuousTimeSeries<Float> throttle = new ContinuousTimeSeries<>(Interpolation.LINEAR);
    /** Milliampere hours. */
    public final ContinuousTimeSeries<Float> batteryUsed = new ContinuousTimeSeries<>(Interpolation.LINEAR);
    /** Watts. */
    public final ContinuousTimeSeries<Float> batteryPower = new ContinuousTimeSeries<>(Interpolation.LINEAR);

    /** Multiples of the gravity of the earth, 1 in level flight. */
    public final ContinuousTimeSeries<Float> gForce = new ContinuousTimeSeries<>(Interpolation.LINEAR);
    /** Metres per second squared, on the axis that shakes most. */
    public final ContinuousTimeSeries<Float> vibration = new ContinuousTimeSeries<>(Interpolation.LINEAR);
    public final ContinuousTimeSeries<Float> angleOfAttack = new ContinuousTimeSeries<>(Interpolation.LINEAR);
    public final ContinuousTimeSeries<Float> sideslip = new ContinuousTimeSeries<>(Interpolation.LINEAR);
    /** Metres. */
    public final ContinuousTimeSeries<Float> gpsAccuracy = new ContinuousTimeSeries<>(Interpolation.LINEAR);
    public final ContinuousTimeSeries<Float> heightAboveGround = new ContinuousTimeSeries<>(Interpolation.LINEAR);
    /** Percent. */
    public final ContinuousTimeSeries<Float> autopilotLoad = new ContinuousTimeSeries<>(Interpolation.LINEAR);
    public final ContinuousTimeSeries<Float> autopilotTemperature = new ContinuousTimeSeries<>(Interpolation.LINEAR);

    // The attitude that the autopilot or the pilot asks for. Not a capability, the horizon shows it.
    public final ContinuousTimeSeries<Float> wantedRoll = new ContinuousTimeSeries<>(Interpolation.SIGNED_ANGLE);
    public final ContinuousTimeSeries<Float> wantedPitch = new ContinuousTimeSeries<>(Interpolation.LINEAR);

    /** Metres. Not a number while the aircraft has no target, and so is the bearing. */
    public final ContinuousTimeSeries<Float> targetDistance = new ContinuousTimeSeries<>(Interpolation.LINEAR);
    public final ContinuousTimeSeries<Float> targetBearing = new ContinuousTimeSeries<>(Interpolation.ANGLE);

    // From -1 to 1. Right, nose up and full throttle are positive.
    public final ContinuousTimeSeries<Float> stickRoll = new ContinuousTimeSeries<>(Interpolation.LINEAR);
    public final ContinuousTimeSeries<Float> stickPitch = new ContinuousTimeSeries<>(Interpolation.LINEAR);
    public final ContinuousTimeSeries<Float> stickThrottle = new ContinuousTimeSeries<>(Interpolation.LINEAR);
    public final ContinuousTimeSeries<Float> stickYaw = new ContinuousTimeSeries<>(Interpolation.LINEAR);

    // Commands from -1 to 1: roll right, nose up, yaw right. The flap is from 0 to 1.
    public final ContinuousTimeSeries<Float> aileron = new ContinuousTimeSeries<>(Interpolation.LINEAR);
    public final ContinuousTimeSeries<Float> elevator = new ContinuousTimeSeries<>(Interpolation.LINEAR);
    public final ContinuousTimeSeries<Float> rudder = new ContinuousTimeSeries<>(Interpolation.LINEAR);
    public final ContinuousTimeSeries<Float> flap = new ContinuousTimeSeries<>(Interpolation.LINEAR);

    public final ChannelLog rcChannels = new ChannelLog();
    public final ChannelLog servoOutputs = new ChannelLog();

    public final DiscreteTimeSeries<Boolean> armed = new DiscreteTimeSeries<>();
    public final DiscreteTimeSeries<String> flightMode = new DiscreteTimeSeries<>();
    /** What the autopilot tells the pilot, "" while there is nothing to show. */
    public final DiscreteTimeSeries<String> message = new DiscreteTimeSeries<>();

    private Home home;
    private Route route;
    private long startTimeUs = Long.MAX_VALUE;
    private long endTimeUs = Long.MIN_VALUE;
    private long extraStartTimeUs = Long.MAX_VALUE;
    private long extraEndTimeUs = Long.MIN_VALUE;
    private List<Waypoint> waypoints = List.of();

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

    /** Like add, for values that older versions did not read. Does not move the start, which saved syncs count from. */
    public <T> void addExtra(TelemetryCapability capability, TimeSeries<T, ?> series, long timeUs, T value) {
        if (value != null) {
            series.add(timeUs, value);
            capabilities.add(capability);
            extraStartTimeUs = Math.min(extraStartTimeUs, timeUs);
            extraEndTimeUs = Math.max(extraEndTimeUs, timeUs);
        }
    }

    /**
     * Adds values that are not a number while they are unknown, or nothing if they are never known.
     * They must be collected first, because a series shows its first value also before the time of it.
     */
    public void addExtra(TelemetryCapability capability, ContinuousTimeSeries<Float> series,
                         ContinuousTimeSeries<Float> collected) {
        if (collected.getBuffer().stream().anyMatch(sample -> Float.isFinite(sample.value()))) {
            collected.getBuffer().forEach(sample -> addExtra(capability, series, sample.timeUs(), sample.value()));
        }
    }

    /** Records the pulse of a channel, which is available once it has a signal. */
    public void addChannel(TelemetryCapability capability, int number, long timeUs, int microseconds) {
        ChannelLog log = capability == TelemetryCapability.RC_CHANNELS ? rcChannels : servoOutputs;
        log.add(number, timeUs, microseconds);
        if (microseconds > 0) {
            capabilities.add(capability);
            extraStartTimeUs = Math.min(extraStartTimeUs, timeUs);
            extraEndTimeUs = Math.max(extraEndTimeUs, timeUs);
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
        if (startTimeUs <= endTimeUs) {
            return startTimeUs;
        }
        return extraStartTimeUs > extraEndTimeUs ? 0 : extraStartTimeUs;
    }

    public double getDurationSeconds() {
        long end = startTimeUs <= endTimeUs ? endTimeUs : Math.max(extraEndTimeUs, getStartTimeUs());
        return (end - getStartTimeUs()) / 1_000_000.0;
    }

    public boolean hasCapability(TelemetryCapability capability) {
        return switch (capability) {
            case POSITION, MAP -> capabilities.contains(TelemetryCapability.LATITUDE)
                    && capabilities.contains(TelemetryCapability.LONGITUDE);
            // The direction is measured from the nose.
            case WAYPOINT -> capabilities.contains(capability) && capabilities.contains(TelemetryCapability.HEADING);
            default -> capabilities.contains(capability);
        };
    }

    /** The channels that were recorded. */
    public EnumSet<TelemetryCapability> getCapabilities() {
        return EnumSet.copyOf(capabilities);
    }

    public void markEstimated(TelemetryCapability capability) {
        estimated.add(capability);
    }

    /** Whether the values were calculated without a sensor for them. */
    public boolean isEstimated(TelemetryCapability capability) {
        return estimated.contains(capability);
    }

    /** The mission in its order, empty if there is none. */
    public List<Waypoint> getWaypoints() {
        return waypoints;
    }

    public void setWaypoints(List<Waypoint> waypoints) {
        this.waypoints = List.copyOf(waypoints);
        route = null;
    }

    public Home getHome() {
        return home;
    }

    public void setHome(Home home) {
        this.home = home;
        capabilities.add(TelemetryCapability.HOME);
    }
}
