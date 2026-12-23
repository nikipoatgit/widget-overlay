package com.nikipo.ardupilotoverlay.export.model;

/** What compresses the video: the processor, or the video unit of the graphics, on a card or built in. */
public enum Processor {
    /** The graphics if they can do it, otherwise the processor. */
    AUTO("Automatic"),
    CPU("Processor (CPU)"),
    NVIDIA("NVIDIA graphics (GPU)"),
    AMD("AMD graphics (GPU)"),
    INTEL("Intel graphics (GPU)"),
    APPLE("Apple graphics (GPU)");

    private final String label;

    Processor(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
