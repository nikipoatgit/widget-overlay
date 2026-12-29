package com.nikipo.widgetoverlay.overlay.widget;

/**
 * Degrees; positive roll is right wing down, positive pitch is nose up.
 *
 * @param wantedRoll  what the autopilot or the pilot asks for, or not a number if the log does not tell
 * @param wantedPitch the same for pitch
 */
public record Attitude(double roll, double pitch, double wantedRoll, double wantedPitch) {

    public Attitude(double roll, double pitch) {
        this(roll, pitch, Double.NaN, Double.NaN);
    }

    public boolean hasWanted() {
        return Double.isFinite(wantedRoll) && Double.isFinite(wantedPitch);
    }
}
