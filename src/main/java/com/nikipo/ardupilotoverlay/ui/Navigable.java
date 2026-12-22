package com.nikipo.ardupilotoverlay.ui;

/** A wizard page controller. */
public interface Navigable {

    /** Called once, after the page's FXML has been loaded. */
    void setOrchestrator(UIOrchestrator orchestrator);

    /** Releases timers and threads when the page's project is replaced. */
    default void close() {
    }
}
