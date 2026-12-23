package com.nikipo.ardupilotoverlay.media;

import com.nikipo.ardupilotoverlay.media.VideoEngine.VideoFrame;
import javafx.application.Platform;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.Consumer;

/**
 * Plays a video with sound. A background thread decodes frames ahead of time;
 * the clock waits for the first frame after a seek and for the sound to start,
 * so picture, sound, and telemetry begin together.
 */
public final class VideoPlayer extends Player {

    private static final Logger logger = LoggerFactory.getLogger(VideoPlayer.class);
    private static final int FRAMES_AHEAD = 8;

    private final VideoEngine engine;
    private final AudioEngine audio;
    private final double fps;
    private final Consumer<VideoFrame> onFrame;
    private final Consumer<Exception> onError;
    private final Thread decoder = new Thread(this::decodeLoop, "video-decoder");

    // Shared with the decoder thread; guarded by lock.
    private final Object lock = new Object();
    private final Deque<VideoFrame> frames = new ArrayDeque<>();
    private Double pendingSeek;
    private int latestSeek;
    private boolean endOfVideo;
    private boolean disposed;

    // Used on the JavaFX thread only.
    private boolean seeking;
    private int startRequest;

    /** The engine must be open. It is not closed by the player, but must not be shared while in use. */
    public VideoPlayer(VideoEngine engine, double start, double end,
                       Consumer<VideoFrame> onFrame, Consumer<Exception> onError) {
        super(start, end);
        this.engine = engine;
        this.audio = new AudioEngine(engine.getSource());
        this.fps = engine.getFPS();
        this.onFrame = onFrame;
        this.onError = onError;
        decoder.setDaemon(true);
        decoder.start();
        seek(start);
    }

    /** Moves by whole frames; negative values step backwards. */
    public void stepFrames(int count) {
        pause();
        seek((Math.round(getCurrentTime() * fps) + count) / fps);
    }

    @Override
    public void setMuted(boolean muted) {
        audio.setMuted(muted);
    }

    @Override
    public void dispose() {
        super.dispose();
        synchronized (lock) {
            disposed = true;
            lock.notifyAll();
        }
        try {
            decoder.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        audio.dispose();
    }

    @Override
    protected void onPlay() {
        if (!seeking) {
            startWithSound();
        }
    }

    @Override
    protected void onPause() {
        startRequest++;
        audio.pause();
    }

    @Override
    protected void onSeek() {
        startRequest++;
        audio.pause();
        seeking = true;
        synchronized (lock) {
            // Only the newest target matters while the user drags the timeline.
            pendingSeek = getCurrentTime();
            latestSeek++;
            lock.notifyAll();
        }
    }

    @Override
    protected void onTick() {
        VideoFrame due = null;
        synchronized (lock) {
            // Several frames may be due between two screen updates; show only
            // the newest so the picture does not fall behind the clock.
            while (!frames.isEmpty() && frames.peek().seconds() <= getCurrentTime() + 0.5 / fps) {
                due = frames.poll();
            }
            lock.notifyAll();
        }
        if (due != null) {
            onFrame.accept(due);
        }
    }

    private void startWithSound() {
        int request = ++startRequest;
        audio.play(getCurrentTime(), () -> Platform.runLater(() -> {
            if (request == startRequest) {
                startClock();
            }
        }));
    }

    private void seekFinished(int seek, VideoFrame frame) {
        synchronized (lock) {
            if (disposed) {
                return;
            }
            seeking = seek != latestSeek;
        }
        if (frame != null) {
            onFrame.accept(frame);
        }
        if (!seeking && isPlaying()) {
            startWithSound();
        }
    }

    private void decodeLoop() {
        while (true) {
            Double target;
            int seek;
            synchronized (lock) {
                while (!disposed && pendingSeek == null
                        && (endOfVideo || frames.size() >= FRAMES_AHEAD)) {
                    try {
                        lock.wait();
                    } catch (InterruptedException e) {
                        return;
                    }
                }
                if (disposed) {
                    return;
                }
                target = pendingSeek;
                seek = latestSeek;
                pendingSeek = null;
            }

            VideoFrame frame = null;
            try {
                frame = target == null ? engine.grabFrame() : engine.grabFrameAt(target);
            } catch (Exception e) {
                logger.error("Cannot read the video at {} s", target, e);
                Platform.runLater(() -> onError.accept(e));
            }

            synchronized (lock) {
                if (seek == latestSeek) {
                    endOfVideo = frame == null;
                    if (target != null) {
                        frames.clear();
                    } else if (frame != null) {
                        frames.add(frame);
                    }
                }
            }
            if (target != null) {
                VideoFrame shown = frame;
                Platform.runLater(() -> seekFinished(seek, shown));
            }
        }
    }
}
