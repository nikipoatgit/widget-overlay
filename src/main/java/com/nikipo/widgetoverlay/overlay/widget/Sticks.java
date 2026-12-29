package com.nikipo.widgetoverlay.overlay.widget;

/**
 * How the user holds the sticks, from -1 to 1. Right, nose up and full throttle are positive.
 * Not a number for a direction whose channel has no signal.
 */
public record Sticks(double roll, double pitch, double throttle, double yaw) {
}
