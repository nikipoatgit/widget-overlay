package com.nikipo.ardupilotoverlay.overlay.editor;

import com.nikipo.ardupilotoverlay.media.Player;
import com.nikipo.ardupilotoverlay.media.VideoInfo;
import com.nikipo.ardupilotoverlay.ui.control.PlayerButtons;
import com.nikipo.ardupilotoverlay.ui.control.TimelineSlider;
import javafx.beans.binding.Bindings;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;

/** Play, seek and mute in one slim row. */
final class PlaybackBar extends HBox {

    PlaybackBar(Player player, VideoInfo videoInfo, boolean hasVideo) {
        super(8);
        Label now = new Label();
        now.textProperty().bind(Bindings.createStringBinding(
                () -> TimelineSlider.format(player.getCurrentTime()), player.currentTimeProperty()));
        now.getStyleClass().add("playback-time");
        Label end = new Label(TimelineSlider.format(player.getEnd()));
        end.getStyleClass().add("playback-time");
        TimelineSlider timeline = new TimelineSlider();
        timeline.attach(player);
        HBox.setHgrow(timeline, Priority.ALWAYS);
        Button mute = PlayerButtons.mute(player, videoInfo);
        mute.setDisable(!hasVideo);

        getChildren().addAll(PlayerButtons.play(player), now, timeline, end, mute);
        setAlignment(Pos.CENTER_LEFT);
    }
}
