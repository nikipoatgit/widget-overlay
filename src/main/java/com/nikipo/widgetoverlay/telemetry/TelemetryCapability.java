package com.nikipo.widgetoverlay.telemetry;

public enum TelemetryCapability {

    ROLL_PITCH,
    HEADING,

    LATITUDE,
    LONGITUDE,
    /** Latitude and longitude together. */
    POSITION,
    MAP,

    ALTITUDE,
    RELATIVE_ALTITUDE,

    GROUND_SPEED,
    AIR_SPEED,
    VERTICAL_SPEED,
    CLIMB_RATE,

    BATTERY_VOLTAGE,
    BATTERY_CURRENT,
    BATTERY_REMAINING,
    HOME,

    FLIGHT_MODE,
    ARMED,

    GPS,
    SATELLITES,

    WIND_SPEED,
    WIND_DIRECTION,

    RSSI,

    THROTTLE,
    BATTERY_USED,
    BATTERY_POWER,
    G_FORCE,
    VIBRATION,
    ANGLE_OF_ATTACK,
    SIDESLIP,
    GPS_ACCURACY,
    HEIGHT_ABOVE_GROUND,
    AUTOPILOT_LOAD,
    AUTOPILOT_TEMPERATURE,

    MESSAGE,
    RC_STICKS,
    RC_CHANNELS,
    SERVO_OUTPUTS,
    CONTROL_SURFACES,
    /** Distance and direction of the current target. */
    WAYPOINT
}
