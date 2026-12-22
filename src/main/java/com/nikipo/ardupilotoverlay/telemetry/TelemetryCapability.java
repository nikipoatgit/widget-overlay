package com.nikipo.ardupilotoverlay.telemetry;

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

    RSSI
}
