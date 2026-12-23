package com.nikipo.ardupilotoverlay.export.model;

/** Size, frame rate and compression of the exported video, worked out from the settings and the source. */
public record OutputFormat(int width, int height, double frameRate, long videoBitrate) {
}
