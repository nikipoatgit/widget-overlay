package com.nikipo.ardupilotoverlay.overlay.widget;

/** The parts of a widget. The properties panel shows the settings of each part together, in this order. */
public enum Section {
    CONTENT("Content", true),
    BACKGROUND("Background", true),
    LAYOUT("Size and rotation", true),
    COLORS("Colours", true),
    TEXT("Text", false),
    BORDER("Border", false),
    SHADOW("Shadow", false),
    SCALE("Scale", false),
    DETAILS("Details", false),
    CORRECTION("Value correction", false);

    private final String label;
    private final boolean basic;

    Section(String label, boolean basic) {
        this.label = label;
        this.basic = basic;
    }

    /** Whether the section is open from the start, because it is needed often. */
    public boolean basic() {
        return basic;
    }

    @Override
    public String toString() {
        return label;
    }
}
