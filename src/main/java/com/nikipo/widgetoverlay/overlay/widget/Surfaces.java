package com.nikipo.widgetoverlay.overlay.widget;

/**
 * Commands from -1 to 1: roll right, nose up, yaw right. The flap is from 0 to 1.
 * Not a number if the log does not have the surface.
 */
public record Surfaces(double aileron, double elevator, double rudder, double flap) {
}
