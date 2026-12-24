package com.nikipo.widgetoverlay.media;

import org.bytedeco.ffmpeg.global.avutil;
import org.bytedeco.javacv.FFmpegFrameGrabber;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.lang.reflect.Proxy;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.ShortBuffer;
import java.nio.file.Path;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.SourceDataLine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Plays to a line that only remembers the sound, because computers that run tests may have no sound device. */
class AudioEngineTest {

    @TempDir
    Path directory;

    private final ByteArrayOutputStream played = new ByteArrayOutputStream();
    private AudioEngine engine;
    /** Called after each block that was written. */
    private Runnable onWrite = () -> {};
    private int starts;

    @BeforeEach
    void createEngine() {
        AudioFormat format = new AudioFormat(TestVideo.SAMPLE_RATE, 16, 2, true, false);
        engine = new AudioEngine(directory.resolve("missing"));
        engine.line = (SourceDataLine) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[]{SourceDataLine.class}, (proxy, method, arguments) -> switch (method.getName()) {
                    case "getFormat" -> format;
                    case "write" -> {
                        played.write((byte[]) arguments[0], (int) arguments[1], (int) arguments[2]);
                        onWrite.run();
                        yield arguments[2];
                    }
                    default -> null;
                });
    }

    @AfterEach
    void disposeEngine() {
        engine.dispose();
    }

    private boolean play(Path video, double seconds) throws Exception {
        played.reset();
        starts = 0;
        try (FFmpegFrameGrabber grabber = new FFmpegFrameGrabber(video.toFile())) {
            grabber.setSampleFormat(avutil.AV_SAMPLE_FMT_S16);
            grabber.setAudioChannels(2);
            grabber.start();
            return engine.playFrom(grabber, seconds, 0, () -> starts++);
        }
    }

    private double playedSeconds() {
        return played.size() / 4.0 / TestVideo.SAMPLE_RATE;
    }

    /** Seconds from the start of playback to the first loud sample. */
    private double toneStart() {
        ShortBuffer samples = ByteBuffer.wrap(played.toByteArray()).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer();
        int i = 0;
        while (Math.abs(samples.get(i)) < 5_000) {
            i++;
        }
        return i / 2.0 / TestVideo.SAMPLE_RATE;
    }

    /** They start before time zero, where FFmpeg cannot seek to. */
    @Test
    void playsMkvFilesFromTheBeginning() throws Exception {
        Path video = TestVideo.write(directory.resolve("video"), "matroska", 30, 90, true, true);
        try (FFmpegFrameGrabber grabber = new FFmpegFrameGrabber(video.toFile())) {
            grabber.start();
            assertTrue(VideoEngine.startTimeUs(grabber) < 0);
        }
        for (double seconds : new double[]{1, 0, 0.01, 2}) {
            assertTrue(play(video, seconds));
            assertEquals(0, toneStart(), 0.05, "from " + seconds);
            assertEquals(3 - seconds, playedSeconds(), 0.1, "from " + seconds);
            assertEquals(1, starts);
        }
    }

    private Path createVideoWithLateSound() throws Exception {
        Path whole = TestVideo.write(directory.resolve("whole"), "mp4", 30, 120, true, true);
        return TestVideo.cut(whole, directory.resolve("video"), "mp4", avutil.AVMEDIA_TYPE_AUDIO, 0, 2);
    }

    @Test
    void waitsForSoundThatBeginsLaterThanThePicture() throws Exception {
        Path video = createVideoWithLateSound();
        for (double seconds : new double[]{0, 1, 3}) {
            assertTrue(play(video, seconds));
            assertEquals(Math.max(0, 2 - seconds), toneStart(), 0.05, "from " + seconds);
            assertEquals(4 - seconds, playedSeconds(), 0.1, "from " + seconds);
            assertEquals(1, starts);
        }
    }

    @Test
    void keepsAGapInTheMiddle() throws Exception {
        Path whole = TestVideo.write(directory.resolve("whole"), "matroska", 30, 150, true, true);
        Path video = TestVideo.cut(whole, directory.resolve("video"), "matroska", avutil.AVMEDIA_TYPE_AUDIO, 1, 3);
        for (double seconds : new double[]{0, 0.5}) {
            assertTrue(play(video, seconds));
            assertEquals(0, toneStart(), 0.05, "from " + seconds);
            assertEquals(5 - seconds, playedSeconds(), 0.1, "from " + seconds);
            assertEquals(1, starts);
        }
    }

    @Test
    void canBePausedWhileItWaitsForSound() throws Exception {
        Path video = createVideoWithLateSound();
        onWrite = engine::pause;
        assertTrue(play(video, 0));
        assertTrue(playedSeconds() < 0.1);
        assertEquals(1, starts);
        assertFalse(play(video, 0), "an outdated request plays nothing");
        assertEquals(0, played.size());
    }
}
