package com.nikipo.widgetoverlay.overlay.widget;

/**
 * Where the autopilot flies to.
 *
 * @param distance  metres
 * @param direction degrees from the nose, -180 to 180, right is positive
 */
public record Target(double distance, double direction) {
}
