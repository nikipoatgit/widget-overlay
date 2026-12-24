package com.nikipo.widgetoverlay.media;

import org.bytedeco.ffmpeg.global.avutil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class VideoEngineTest {

    private static final int FRAMES = 90;
    private static final double FPS = 30;

    @TempDir
    Path directory;

    /** Three seconds of video. MPEG-TS files do not start at time zero. */
    private Path createVideo(String format) throws Exception {
        return TestVideo.write(directory.resolve("video"), format, FPS, FRAMES, false, true);
    }

    @ParameterizedTest
    @ValueSource(strings = {"mp4", "mpegts"})
    void findsTheExactFrameAtAnyTime(String format) throws Exception {
        VideoEngine engine = new VideoEngine(createVideo(format));
        try {
            assertEquals(0, engine.grabFrame().seconds(), 0.001);
            for (int index : new int[]{0, 1, 2, 44, 45, 46, 10, 89, 88}) {
                assertEquals(index / FPS, engine.grabFrameAt(index / FPS).seconds(), 0.001, "frame " + index);
            }
        } finally {
            engine.close();
        }
    }

    /** MKV stores whole milliseconds. With AAC sound it also starts before time zero. */
    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void findsTheExactFrameWhenTimesAreRounded(boolean sound) throws Exception {
        Path file = TestVideo.write(directory.resolve("video"), "matroska", 60, 180, sound, true);
        VideoEngine engine = new VideoEngine(file);
        try {
            double first = engine.grabFrame().seconds();
            for (int index : new int[]{100, 0, 1, 2, 8, 44, 45, 46, 179, 5, 0}) {
                double seconds = first + index / 60.0;
                assertEquals(seconds, engine.grabFrameAt(seconds).seconds(), 0.0015, "frame " + index);
            }
        } finally {
            engine.close();
        }
    }

    @Test
    void findsTheLengthOfAnInterruptedRecording() throws Exception {
        Path file = TestVideo.write(directory.resolve("video"), "matroska", FPS, FRAMES, true, false);
        VideoEngine engine = new VideoEngine(file);
        try {
            assertEquals(FRAMES / FPS, engine.getDuration(), 0.05);
            assertEquals((FRAMES - 1) / FPS, engine.grabFrameAt(100).seconds(), 0.05);
        } finally {
            engine.close();
        }
    }

    /** Screen recordings store no frames while nothing changes. */
    @Test
    void showsTheFrameBeforeAGap() throws Exception {
        Path whole = TestVideo.write(directory.resolve("whole"), "mp4", FPS, 180, false, true);
        Path file = TestVideo.cut(whole, directory.resolve("gap"), "mp4", avutil.AVMEDIA_TYPE_VIDEO, 0.99, 4.49);
        VideoEngine engine = new VideoEngine(file);
        try {
            assertEquals(29 / FPS, engine.grabFrameAt(3).seconds(), 0.001);
            assertEquals(135 / FPS, engine.grabFrame().seconds(), 0.001);
            assertEquals(136 / FPS, engine.grabFrame().seconds(), 0.001);
            engine.grabFrameAt(3);
            assertEquals(10 / FPS, engine.grabFrameAt(10 / FPS).seconds(), 0.001);
            assertEquals(11 / FPS, engine.grabFrame().seconds(), 0.001);
        } finally {
            engine.close();
        }
    }

    /** Thermal cameras often record less than ten frames per second. */
    @Test
    void showsTheCurrentFrameOfASlowVideo() throws Exception {
        VideoEngine engine = new VideoEngine(
                TestVideo.write(directory.resolve("video"), "mp4", 5, 30, false, true));
        try {
            assertEquals(3, engine.grabFrameAt(3.1).seconds(), 0.001);
            assertEquals(3.2, engine.grabFrame().seconds(), 0.001);
            assertEquals(0, engine.grabFrameAt(0.15).seconds(), 0.001);
        } finally {
            engine.close();
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"mp4", "mpegts"})
    void seekingPastTheEndGivesTheLastFrame(String format) throws Exception {
        VideoEngine engine = new VideoEngine(createVideo(format));
        try {
            assertEquals((FRAMES - 1) / FPS, engine.grabFrameAt(100).seconds(), 0.001);
            assertNull(engine.grabFrame());
        } finally {
            engine.close();
        }
    }

    @ParameterizedTest
    @ValueSource(strings = "mp4")
    void decodesOpaqueBgraPixels(String format) throws Exception {
        VideoEngine engine = new VideoEngine(createVideo(format));
        try {
            VideoEngine.VideoFrame frame = engine.grabFrameAt(2);
            assertArrayEquals(new int[]{64, 48, 64 * 48 * 4},
                    new int[]{frame.width(), frame.height(), frame.pixels().length});
            assertEquals(120, frame.pixels()[0] & 0xFF, 6, "blue of frame 60");
            assertEquals(255, frame.pixels()[3] & 0xFF, "alpha");
            assertEquals(64 / 48.0, engine.getSourceAspect(), 0.001);
        } finally {
            engine.close();
        }
    }
}
