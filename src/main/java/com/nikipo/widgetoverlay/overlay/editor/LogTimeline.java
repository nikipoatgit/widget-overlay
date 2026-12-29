package com.nikipo.widgetoverlay.overlay.editor;

import com.nikipo.widgetoverlay.media.Player;
import com.nikipo.widgetoverlay.overlay.model.LogSync;
import com.nikipo.widgetoverlay.overlay.model.OverlayDocument;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.Region;

/**
 * Shows how the video and the log lie on the same time line. If they have no moment in common, the time between
 * them is shortened to a small gap.
 */
final class LogTimeline extends Region {

    static final double ROW_HEIGHT = 24;
    static final double GAP = 6;
    /** Width of the time between video and log. */
    private static final double BREAK_WIDTH = 40;
    private static final double MARK_WIDTH = 2;

    private final OverlayDocument document;
    private final Player player;
    private final double logDuration;

    private final Region video = part("sync-bar");
    private final Region log = part("sync-bar");
    private final Region event = part("sync-event");
    private final Region now = part("sync-now");
    private final Label dots = new Label("\u2026");

    private double eventSeconds;

    LogTimeline(OverlayDocument document, Player player, double logDuration) {
        this.document = document;
        this.player = player;
        this.logDuration = logDuration;
        dots.setManaged(false);
        dots.setAlignment(Pos.CENTER);
        getChildren().addAll(video, log, event, now, dots);
        setMinHeight(USE_PREF_SIZE);
        setPrefHeight(2 * ROW_HEIGHT + GAP);
        player.currentTimeProperty().addListener(observable -> requestLayout());
    }

    private static Region part(String styleClass) {
        Region region = new Region();
        region.getStyleClass().add(styleClass);
        region.setManaged(false);
        return region;
    }

    /** Marks a moment of the log. */
    void showEvent(double logSeconds) {
        eventSeconds = logSeconds;
        requestLayout();
    }

    @Override
    protected void layoutChildren() {
        LogSync sync = document.getSync();
        double videoStart = player.getStart();
        double videoLength = player.getEnd() - videoStart;
        double logStart = sync.videoSeconds(0);
        double logLength = sync.videoSeconds(logDuration) - logStart;
        boolean videoFirst = videoStart < logStart;
        double between = videoFirst ? logStart - player.getEnd() : videoStart - logStart - logLength;
        boolean apart = between > 0;
        double breakWidth = apart ? BREAK_WIDTH : 0;
        double shown = apart ? videoLength + logLength
                : Math.max(player.getEnd(), logStart + logLength) - Math.min(videoStart, logStart);
        double scale = Math.max(0, getWidth() - breakWidth) / Math.max(0.001, shown);

        // The one that starts first begins at the left edge.
        double second = (Math.abs(videoStart - logStart) - Math.max(0, between)) * scale + breakWidth;
        double videoX = videoFirst ? 0 : second;
        double logX = videoFirst ? second : 0;
        double logY = ROW_HEIGHT + GAP;
        place(video, videoX, 0, videoLength * scale, ROW_HEIGHT);
        place(log, logX, logY, logLength * scale, ROW_HEIGHT);
        place(event, mark(logX + eventSeconds / sync.speed() * scale), logY, MARK_WIDTH, ROW_HEIGHT);
        place(now, mark(videoX + (player.getCurrentTime() - videoStart) * scale), 0, MARK_WIDTH, getHeight());
        dots.setVisible(apart);
        place(dots, second - breakWidth, 0, breakWidth, getHeight());
    }

    /** Marks at the right end stay visible. */
    private double mark(double x) {
        return Math.max(0, Math.min(getWidth() - MARK_WIDTH, x));
    }

    private static void place(Region region, double x, double y, double width, double height) {
        region.resizeRelocate(x, y, Math.max(1, width), height);
    }
}
