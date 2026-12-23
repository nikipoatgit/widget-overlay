package com.nikipo.ardupilotoverlay.ui.control;

import com.nikipo.ardupilotoverlay.media.Player;
import javafx.beans.InvalidationListener;
import javafx.scene.control.Skin;
import javafx.scene.control.Slider;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Region;

/** Shows a player's position and lets the user click, drag, or use arrow keys to seek. */
public class TimelineSlider extends Slider {

    /** The coloured part of the line, up to the current time. */
    private final Region passed = new Region();
    private boolean updating;
    private boolean resumeAfterDrag;

    public TimelineSlider() {
        setMaxWidth(Double.MAX_VALUE);
        setBlockIncrement(1);
        getStyleClass().add("timeline");
        passed.getStyleClass().add("passed");
        passed.setManaged(false);
        passed.setMouseTransparent(true);
    }

    @Override
    protected Skin<?> createDefaultSkin() {
        Skin<?> skin = super.createDefaultSkin();
        Region track = (Region) lookup(".track");
        Region thumb = (Region) lookup(".thumb");
        getChildren().add(getChildren().indexOf(track) + 1, passed);
        InvalidationListener follow = observable -> passed.resizeRelocate(track.getLayoutX(), track.getLayoutY(),
                Math.max(0, thumb.getLayoutX() + thumb.getWidth() / 2 - track.getLayoutX()), track.getHeight());
        thumb.layoutXProperty().addListener(follow);
        thumb.widthProperty().addListener(follow);
        track.layoutXProperty().addListener(follow);
        track.layoutYProperty().addListener(follow);
        track.heightProperty().addListener(follow);
        return skin;
    }

    public void attach(Player player) {
        setMin(player.getStart());
        setMax(player.getEnd());
        setValue(player.getCurrentTime());
        player.currentTimeProperty().addListener((observable, oldValue, newValue) -> {
            updating = true;
            setValue(newValue.doubleValue());
            updating = false;
        });
        // Any other change comes from the user.
        valueProperty().addListener((observable, oldValue, newValue) -> {
            if (!updating) {
                player.seek(newValue.doubleValue());
            }
        });
        addEventFilter(MouseEvent.MOUSE_PRESSED, event -> {
            resumeAfterDrag = player.isPlaying();
            player.pause();
        });
        addEventFilter(MouseEvent.MOUSE_RELEASED, event -> {
            if (resumeAfterDrag) {
                player.play();
            }
        });
    }

    /** Formats seconds as mm:ss, or h:mm:ss for long videos. */
    public static String format(double seconds) {
        int total = (int) Math.max(0, seconds);
        return total >= 3600
                ? String.format("%d:%02d:%02d", total / 3600, total % 3600 / 60, total % 60)
                : String.format("%02d:%02d", total / 60, total % 60);
    }
}
