package com.nikipo.widgetoverlay.ui.control;

import javafx.scene.shape.SVGPath;

/** The icons of the app: thin lines, except for play and pause. */
public enum Symbol {
    PLAY("M0 0 L11 6.5 L0 13 Z", true),
    PAUSE("M0 0 H3.5 V13 H0 Z M7.5 0 H11 V13 H7.5 Z", true),
    SOUND("M0 5 H3 L7.5 1 V14 L3 10 H0 Z M10.5 5 Q12.5 7.5 10.5 10 M13 2.5 Q17 7.5 13 12.5", false),
    MUTED("M0 5 H3 L7.5 1 V14 L3 10 H0 Z M10.5 5.25 L15 9.75 M15 5.25 L10.5 9.75", false),
    FRAME_BACK("M5 0 L0 5 L5 10", false),
    FRAME_FORWARD("M0 0 L5 5 L0 10", false),
    TO_START("M0 0 V10 M8 0 L3 5 L8 10", false),
    TO_END("M0 0 L5 5 L0 10 M8 0 V10", false),
    UP("M0 5 L5 0 L10 5", false),
    DOWN("M0 0 L5 5 L10 0", false),
    REMOVE("M0 0 L8 8 M8 0 L0 8", false),
    RESET("M1 1 V4.5 H4.5 M1.3 4.5 A4.5 4.5 0 1 1 1.2 7.5", false),
    SNAP_EDGES("M0 0 H14 V13 H0 Z M0 6 H7 V0", false),
    SNAP_WIDGETS("M0 0 V14 M3 1.5 H14 V5.5 H3 Z M3 8.5 H10 V12.5 H3 Z", false),
    SNAP_GRID("M4.5 0 V14 M9.5 0 V14 M0 4.5 H14 M0 9.5 H14", false),
    SNAP_RIGHT_ANGLES("M0 0 V13 H13 M0 7 H6 V13", false),
    BELL("M2 11 V6.5 A5 5 0 0 1 12 6.5 V11 L13.5 12.5 H0.5 Z M5.5 15 H8.5", false),
    SHOW_GRID("M0 7 Q8 -3 16 7 Q8 17 0 7 Z M5.5 7 A2.5 2.5 0 1 0 10.5 7 A2.5 2.5 0 1 0 5.5 7 Z", false);

    private final String path;
    private final boolean filled;

    Symbol(String path, boolean filled) {
        this.path = path;
        this.filled = filled;
    }

    public SVGPath createIcon() {
        SVGPath icon = new SVGPath();
        icon.setContent(path);
        icon.getStyleClass().add(filled ? "symbol-filled" : "symbol");
        return icon;
    }
}
