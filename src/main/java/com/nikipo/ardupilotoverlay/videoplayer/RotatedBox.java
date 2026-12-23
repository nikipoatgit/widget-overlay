package com.nikipo.ardupilotoverlay.videoplayer;

/** Size of the upright box around a rotated video, measured in heights of the video. */
public record RotatedBox(double width, double height) {

    /** @param aspect width of the video divided by its height */
    public static RotatedBox of(double aspect, double degrees) {
        double radians = Math.toRadians(degrees);
        double cosine = Math.abs(Math.cos(radians));
        double sine = Math.abs(Math.sin(radians));
        return new RotatedBox(aspect * cosine + sine, aspect * sine + cosine);
    }
}
