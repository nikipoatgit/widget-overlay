package com.nikipo.widgetoverlay.overlay.style;

/**
 * What a widget shows, which decides the styles that suit it.
 *
 * @param right whether the widget belongs on the right of the video, so text lines up with that edge
 * @param min   usual lowest value, for kinds with a scale
 * @param max   usual highest value, for kinds with a scale
 * @param step  a good distance between the numbers of a scale
 */
public record Subject(Kind kind, Reading reading, Icon icon, boolean right, double min, double max, double step) {

    public enum Kind {
        /** A number without usual limits, such as the latitude or the distance to home. */
        NUMBER(false),
        /** A number between limits, such as the speed. */
        RANGE(true),
        /** A number that is positive or negative, such as the climb rate. */
        CLIMB(true),
        BATTERY(true),
        /** The more the better, such as the number of satellites. */
        SIGNAL(true),
        HEADING(false),
        /** Where the wind comes from. */
        WIND_DIRECTION(false),
        /** Words, such as the flight mode. */
        STATE(false),
        ATTITUDE(false),
        POSITION(false),
        MAP(false),
        /** Whole sentences that are shown for a while, and often nothing. */
        MESSAGE(false),
        STICKS(false),
        /** Channels of the receiver or of the outputs. */
        CHANNELS(false),
        /** Control surfaces. */
        SURFACES(false),
        /** Distance and direction of a target. */
        WAYPOINT(false);

        private final boolean scale;

        Kind(boolean scale) {
            this.scale = scale;
        }

        /** Whether min, max and step are meaningful. */
        public boolean hasScale() {
            return scale;
        }
    }

    public Subject(Kind kind, Reading reading, Icon icon, boolean right) {
        this(kind, reading, icon, right, 0, 0, 0);
    }

    /** Of all kinds that show a single number. */
    public NumberReading number() {
        return (NumberReading) reading;
    }

    public StatusReading status() {
        return (StatusReading) reading;
    }

    public PositionReading position() {
        return (PositionReading) reading;
    }
}
