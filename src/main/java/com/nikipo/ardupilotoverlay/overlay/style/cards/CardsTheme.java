package com.nikipo.ardupilotoverlay.overlay.style.cards;

import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.LevelColors;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.StateColors;

/** The colours of a set of cards: dark slate with white text, or a pale tint with dark text. */
record CardsTheme(String panel, String text, String label, String accent, String second, String track,
                  LevelColors levels, StateColors states) {

    static final String FONT = "Outfit";
    static final double CORNERS = 20;
    static final double PADDING = 20;

    static final CardsTheme DARK = new CardsTheme("#18222ee6", "#ffffffff", "#b4c0ccff", "#4fc3d9ff", "#b3b8f5ff",
            "#ffffff40", LevelColors.DEFAULT,
            new StateColors("#cbd5e1ff", "#4fc3d9ff", Drawing.GOOD, Drawing.WARNING, Drawing.BAD));
    /** Its colours are darker, because they lie on a pale card. */
    static final CardsTheme LIGHT = new CardsTheme("#e8f0f3eb", "#15212cff", "#465663ff", "#0d7f97ff", "#5a5fc0ff",
            "#15212c38", new LevelColors("#15805dff", "#b45f06ff", "#c0364cff"),
            new StateColors("#4a5a68ff", "#0d7f97ff", "#15805dff", "#b45f06ff", "#c0364cff"));

    CardsTheme withText(String newText, String newLabel) {
        return new CardsTheme(panel, newText, newLabel, accent, second, track, levels, states);
    }

    PanelLook tile() {
        return PanelLook.box(panel, CORNERS, PADDING);
    }
}
