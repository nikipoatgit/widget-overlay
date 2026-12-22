package com.nikipo.ardupilotoverlay.ui;

import com.nikipo.ardupilotoverlay.videoplayer.Player;
import com.nikipo.ardupilotoverlay.videoplayer.VideoInfo;
import javafx.scene.control.Button;

/** The buttons that every page with a player has. */
public final class PlayerButtons {

    private PlayerButtons() {
    }

    public static Button play(Player player) {
        SymbolButton button = new SymbolButton();
        Runnable show = () -> {
            button.setSymbol(player.isPlaying() ? Symbol.PAUSE : Symbol.PLAY);
            button.setTip(player.isPlaying() ? "Pause (Space)" : "Play (Space)");
        };
        player.playingProperty().addListener((observable, wasPlaying, playing) -> show.run());
        show.run();
        button.setOnAction(event -> player.togglePlayPause());
        return button;
    }

    /** The choice is kept in the video's settings. */
    public static Button mute(Player player, VideoInfo videoInfo) {
        SymbolButton button = new SymbolButton();
        Runnable show = () -> {
            player.setMuted(videoInfo.isMuted());
            button.setSymbol(videoInfo.isMuted() ? Symbol.MUTED : Symbol.SOUND);
            button.setTip(videoInfo.isMuted() ? "Unmute" : "Mute");
        };
        show.run();
        button.setOnAction(event -> {
            videoInfo.setMuted(!videoInfo.isMuted());
            show.run();
        });
        return button;
    }
}
