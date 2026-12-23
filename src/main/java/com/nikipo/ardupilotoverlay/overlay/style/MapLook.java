package com.nikipo.ardupilotoverlay.overlay.style;

/**
 * What a {@link MapStyle} looks like until the user changes it.
 *
 * @param follow       whether the map moves with the aircraft and turns with its nose, instead of showing the whole flight
 * @param arrow        whether the aircraft is an arrow instead of a dot
 * @param colorBySpeed whether the path is coloured by speed instead of with the path colour
 * @param dotColor     also of all text
 * @param trackColor   of the path ahead and the distance rings
 */
public record MapLook(double width, double height, PanelLook panel, boolean follow, boolean arrow, boolean colorBySpeed,
                      boolean northArrow, boolean scaleBar, boolean rings, String pathColor, String dotColor,
                      String trackColor,
                      String font) {

    public static MapLook wholeFlight(PanelLook panel) {
        return new MapLook(360, 360, panel, false, false, false, false, false, false, "#38bdf8ff", "#ffffffff",
                trackOn(panel), "Modern");
    }

    public static MapLook following(PanelLook panel) {
        return new MapLook(360, 360, panel, true, true, false, false, false, true, "#38bdf8ff", "#ffffffff",
                trackOn(panel), "Modern");
    }

    /** Thin lines straight on the video need to be stronger. */
    private static String trackOn(PanelLook panel) {
        return panel.shown() ? "#ffffff66" : "#ffffffb3";
    }

    /** @param newTrack colour of the path ahead and the distance rings */
    public MapLook withTrack(String newTrack) {
        return new MapLook(width, height, panel, follow, arrow, colorBySpeed, northArrow, scaleBar, rings,
                pathColor, dotColor, newTrack, font);
    }

    public MapLook withSize(double newWidth, double newHeight) {
        return new MapLook(newWidth, newHeight, panel, follow, arrow, colorBySpeed, northArrow, scaleBar, rings,
                pathColor, dotColor, trackColor, font);
    }

    public MapLook withColors(String newPath, String newDot) {
        return new MapLook(width, height, panel, follow, arrow, colorBySpeed, northArrow, scaleBar, rings,
                newPath, newDot, trackColor, font);
    }

    public MapLook withFont(String newFont) {
        return new MapLook(width, height, panel, follow, arrow, colorBySpeed, northArrow, scaleBar, rings,
                pathColor, dotColor, trackColor, newFont);
    }

    public MapLook withArrow() {
        return new MapLook(width, height, panel, follow, true, colorBySpeed, northArrow, scaleBar, rings,
                pathColor, dotColor, trackColor, font);
    }

    public MapLook coloredBySpeed() {
        return new MapLook(width, height, panel, follow, arrow, true, northArrow, scaleBar, rings,
                pathColor, dotColor, trackColor, font);
    }

    /** With a north arrow and a scale. */
    public MapLook withDetails() {
        return new MapLook(width, height, panel, follow, arrow, colorBySpeed, true, true, rings,
                pathColor, dotColor, trackColor, font);
    }
}
