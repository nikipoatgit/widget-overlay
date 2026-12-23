package com.nikipo.ardupilotoverlay.overlay.widget;

/**
 * Converts between saved positions and pixels, for one direction. From 0 to 1 a widget moves through the free
 * space of the video, from edge to edge. Below 0 and above 1 it leaves the video: at -0.5 half of it is hidden.
 */
public final class Placement {

    private Placement() {
    }

    /** Where a widget starts, in pixels from the left or upper edge of the video. */
    public static double start(double position, double size, double surface) {
        double first = Math.min(0, surface - size);
        double last = Math.max(0, surface - size);
        if (position < 0) {
            return first + position * outsideStep(size, surface);
        }
        if (position > 1) {
            return last + (position - 1) * outsideStep(size, surface);
        }
        return first + position * (last - first);
    }

    /** The position of a widget that starts at this pixel. */
    public static double position(double start, double size, double surface) {
        double first = Math.min(0, surface - size);
        double last = Math.max(0, surface - size);
        if (start < first) {
            return (start - first) / outsideStep(size, surface);
        }
        if (start > last) {
            return 1 + (start - last) / outsideStep(size, surface);
        }
        // A widget as large as the video has no free space.
        return first == last ? 0.5 : (start - first) / (last - first);
    }

    private static double outsideStep(double size, double surface) {
        return Math.min(size, surface);
    }
}
