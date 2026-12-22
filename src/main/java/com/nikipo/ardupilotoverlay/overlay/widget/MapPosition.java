package com.nikipo.ardupilotoverlay.overlay.widget;

import com.nikipo.ardupilotoverlay.telemetry.Route;

/**
 * Where the aircraft is on its route.
 *
 * @param x       metres east of the start
 * @param y       metres north of the start
 * @param passed  number of route points already reached
 * @param heading direction of the nose in degrees; 0 if unknown
 */
public record MapPosition(Route route, double x, double y, int passed, double heading) {
}
