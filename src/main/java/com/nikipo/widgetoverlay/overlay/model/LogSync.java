package com.nikipo.widgetoverlay.overlay.model;

/**
 * How the log lies on the video. All times are in seconds. Log times count from the start of the log, video
 * times from the start of the video file.
 *
 * @param offsetSeconds how far the log is when the video starts. Negative if the log starts later
 * @param speed         how many seconds of the log pass in one second of the video
 */
public record LogSync(double offsetSeconds, double speed) {

    /** The log starts together with the video. */
    public static final LogSync NONE = new LogSync(0, 1);
    public static final double MIN_SPEED = 0.01;
    public static final double MAX_SPEED = 100;

    /** The log time that belongs to a video time. It can be outside the log. */
    public double logSeconds(double videoSeconds) {
        return offsetSeconds + videoSeconds * speed;
    }

    /** The video time at which a moment of the log is shown. */
    public double videoSeconds(double logSeconds) {
        return (logSeconds - offsetSeconds) / speed;
    }

    /** Shows a moment of the log at a video time. */
    public LogSync matching(double logSeconds, double videoSeconds) {
        return new LogSync(logSeconds - videoSeconds * speed, speed);
    }

    /** What is shown at the video time stays the same. */
    public LogSync withSpeed(double newSpeed, double videoSeconds) {
        return new LogSync(0, Math.clamp(newSpeed, MIN_SPEED, MAX_SPEED))
                .matching(logSeconds(videoSeconds), videoSeconds);
    }
}
