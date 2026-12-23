package com.nikipo.ardupilotoverlay.media;

/** Plays time only, for projects without a video. */
public final class ClockPlayer extends Player {

    public ClockPlayer(double durationSeconds) {
        super(0, durationSeconds);
    }

    @Override
    protected void onPlay() {
        startClock();
    }

    @Override
    protected void onSeek() {
        startClock();
    }
}
