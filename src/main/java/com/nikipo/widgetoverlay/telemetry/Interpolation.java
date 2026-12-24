package com.nikipo.widgetoverlay.telemetry;

public enum Interpolation {

    NONE,
    LINEAR,
    /** Degrees from 0 to 360, such as a heading. Takes the shortest way through north. */
    ANGLE,
    /** Degrees from -180 to 180, such as roll and longitude. Takes the shortest way through 180. */
    SIGNED_ANGLE

}