package com.nikipo.ardupilotoverlay.videoplayer;

import javafx.animation.AnimationTimer;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.ReadOnlyDoubleProperty;
import javafx.beans.property.ReadOnlyDoubleWrapper;

/**
 * Plays the time range [start, end] in seconds. This class owns the only
 * playback clock; subclasses decide what is shown and when the clock may run.
 * Must be used on the JavaFX thread.
 */
public abstract class Player {

    private final double start;
    private final double end;
    private final ReadOnlyDoubleWrapper currentTime = new ReadOnlyDoubleWrapper();
    private final ReadOnlyBooleanWrapper playing = new ReadOnlyBooleanWrapper();
    private final AnimationTimer timer = new AnimationTimer() {
        @Override
        public void handle(long now) {
            tick();
        }
    };

    private boolean clockRunning;
    private double clockStartSeconds;
    private long clockStartNanos;

    protected Player(double start, double end) {
        this.start = start;
        this.end = end;
        currentTime.set(start);
    }

    public final double getStart() { return start; }
    public final double getEnd() { return end; }
    public final double getCurrentTime() { return currentTime.get(); }
    public final ReadOnlyDoubleProperty currentTimeProperty() { return currentTime.getReadOnlyProperty(); }
    public final boolean isPlaying() { return playing.get(); }
    public final ReadOnlyBooleanProperty playingProperty() { return playing.getReadOnlyProperty(); }

    /** Starts playback, from the beginning if the end was reached. */
    public final void play() {
        if (isPlaying()) {
            return;
        }
        if (getCurrentTime() >= end) {
            seek(start);
        }
        playing.set(true);
        timer.start();
        onPlay();
    }

    public final void pause() {
        if (!isPlaying()) {
            return;
        }
        clockRunning = false;
        timer.stop();
        playing.set(false);
        onPause();
    }

    public final void togglePlayPause() {
        if (isPlaying()) {
            pause();
        } else {
            play();
        }
    }

    public final void seek(double seconds) {
        clockRunning = false;
        currentTime.set(Math.max(start, Math.min(end, seconds)));
        onSeek();
    }

    public void setMuted(boolean muted) {
    }

    /** Stops playback and releases threads. The player cannot be used afterwards. */
    public void dispose() {
        pause();
    }

    /** Subclasses call this once playback at the current time can really begin. */
    protected final void startClock() {
        if (isPlaying()) {
            clockStartSeconds = getCurrentTime();
            clockStartNanos = System.nanoTime();
            clockRunning = true;
        }
    }

    protected abstract void onPlay();

    protected abstract void onSeek();

    protected void onPause() {
    }

    protected void onTick() {
    }

    private void tick() {
        if (!clockRunning) {
            return;
        }
        double elapsed = (System.nanoTime() - clockStartNanos) / 1_000_000_000.0;
        currentTime.set(Math.min(end, clockStartSeconds + elapsed));
        onTick();
        if (getCurrentTime() >= end) {
            pause();
        }
    }
}
