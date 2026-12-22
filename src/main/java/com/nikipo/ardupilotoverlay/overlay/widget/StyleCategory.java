package com.nikipo.ardupilotoverlay.overlay.widget;

/** Families of styles that look good together. Every widget has at least one style in each. */
public enum StyleCategory {
    /** Smoked see-through panels with a bright rim. */
    GLASS("Glass"),
    /** Plain type and thin lines, without backgrounds. */
    MINIMAL("Minimal"),
    /** Open arcs around large numbers. */
    ARC("Arc"),
    /** Solid tiles with a label, a value and a small chart. */
    CARDS("Cards"),
    /** Calm black and white, like the broadcast of a rocket launch. */
    LAUNCH("Launch"),
    /** Flat strips and blocks, like sports graphics on television. */
    BROADCAST("Broadcast"),
    /** Slanted, segmented and bold, like the display of a racing car. */
    RACING("Racing"),
    /** Tapes and dials of modern flight displays. */
    COCKPIT("Cockpit"),
    /** Round dials with needles. */
    CLASSIC("Classic gauges"),
    /** Line drawings in one colour, like a head-up display. */
    HUD("HUD");

    private final String label;

    StyleCategory(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
