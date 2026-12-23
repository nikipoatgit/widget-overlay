package com.nikipo.ardupilotoverlay.overlay.style;

/**
 * What the background of a style looks like until the user changes it.
 *
 * @param shown       whether there is a background at first; the user can always turn it on and off
 * @param color       see-through if its last two digits are less than ff
 * @param round       an ellipse instead of a rectangle
 * @param corners     radius of rounded corners
 * @param padding     room between the edge and the content
 * @param borderWidth 0 for no border; a border does not need a background
 */
public record PanelLook(boolean shown, String color, boolean round, double corners, double padding,
                        double borderWidth, String borderColor) {

    private static final String DARK = "#0f172a99";
    private static final String LIGHT_BORDER = "#ffffff80";

    /** No background, but a suitable one appears when the user turns it on. */
    public static PanelLook none() {
        return new PanelLook(false, DARK, false, 14, 16, 0, LIGHT_BORDER);
    }

    public static PanelLook box(String color, double corners, double padding) {
        return new PanelLook(true, color, false, corners, padding, 0, LIGHT_BORDER);
    }

    /** A round background for round instruments. */
    public static PanelLook disc(String color, double padding) {
        return new PanelLook(true, color, true, 0, padding, 0, LIGHT_BORDER);
    }

    public PanelLook withBorder(double width, String color) {
        return new PanelLook(shown, this.color, round, corners, padding, width, color);
    }

    public PanelLook hidden() {
        return new PanelLook(false, color, round, corners, padding, borderWidth, borderColor);
    }
}
