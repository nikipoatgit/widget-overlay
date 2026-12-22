package com.nikipo.ardupilotoverlay.videoplayer;

import org.bytedeco.ffmpeg.global.avcodec;
import org.bytedeco.javacv.FFmpegFrameRecorder;
import org.bytedeco.javacv.Frame;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.ByteBuffer;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class VideoEngineTest {

    private static final int FRAMES = 90;
    private static final double FPS = 30;

    @TempDir
    Path directory;

    /** Three seconds of video whose frames get steadily brighter. MPEG-TS files do not start at time zero. */
    private Path createVideo(String format) throws Exception {
        Path file = directory.resolve("video." + format);
        try (FFmpegFrameRecorder recorder = new FFmpegFrameRecorder(file.toFile(), 64, 48)) {
            recorder.setFormat(format.equals("ts") ? "mpegts" : format);
            recorder.setVideoCodec(avcodec.AV_CODEC_ID_MPEG4);
            recorder.setFrameRate(FPS);
            recorder.setGopSize(45);
            recorder.start();
            for (int i = 0; i < FRAMES; i++) {
                Frame frame = new Frame(64, 48, Frame.DEPTH_UBYTE, 3);
                ByteBuffer pixels = (ByteBuffer) frame.image[0];
                while (pixels.hasRemaining()) {
                    pixels.put((byte) (i * 2));
                }
                pixels.flip();
                recorder.record(frame);
            }
        }
        return file;
    }

    @ParameterizedTest
    @ValueSource(strings = {"mp4", "ts"})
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

    @ParameterizedTest
    @ValueSource(strings = {"mp4", "ts"})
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
