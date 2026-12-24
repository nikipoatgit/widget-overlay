package com.nikipo.widgetoverlay.export;

import com.nikipo.widgetoverlay.export.model.ExportSettings;
import com.nikipo.widgetoverlay.export.model.OutputFormat;
import com.nikipo.widgetoverlay.export.model.Processor;
import com.nikipo.widgetoverlay.media.TestVideo;
import org.bytedeco.ffmpeg.global.avutil;
import org.bytedeco.javacv.FFmpegFrameGrabber;
import org.bytedeco.javacv.Frame;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.ShortBuffer;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SoundTrackTest {

    private static final double FPS = 30;

    @TempDir
    Path directory;

    /** A tone without the part between two times. */
    private Path createVideo(String format, double from, double to) throws Exception {
        Path whole = TestVideo.write(directory.resolve("whole"), format, FPS, 150, true, true);
        return TestVideo.cut(whole, directory.resolve("video"), format, avutil.AVMEDIA_TYPE_AUDIO, from, to);
    }

    /** Copies the sound from this second on and returns the loudest sample of each tenth of a second. */
    private int[] copy(Path video, double startSeconds, double seconds) throws Exception {
        ExportSettings settings = new ExportSettings();
        settings.setProcessor(Processor.CPU);
        Path file = directory.resolve("copy.mp4");
        OutputFormat output = new OutputFormat(320, 180, 30, 1_000_000);
        try (SoundTrack track = SoundTrack.open(video, startSeconds);
             VideoEncoder encoder = VideoEncoder.open(file, settings, output, true)) {
            encoder.writePicture(new int[320 * 180]);
            track.copyTo(encoder, seconds);
            encoder.finish();
        }
        int[] loudest = new int[(int) Math.round(seconds * 10)];
        try (FFmpegFrameGrabber grabber = new FFmpegFrameGrabber(file.toFile())) {
            grabber.setSampleFormat(avutil.AV_SAMPLE_FMT_S16);
            grabber.start();
            Frame frame;
            while ((frame = grabber.grabSamples()) != null) {
                ShortBuffer samples = (ShortBuffer) frame.samples[0];
                for (int i = 0; samples.hasRemaining(); i++) {
                    double time = frame.timestamp / 1_000_000.0 + Math.floorDiv(i, 2) / (double) frame.sampleRate;
                    int value = Math.abs(samples.get());
                    int tenth = (int) (time * 10);
                    if (time >= 0 && tenth < loudest.length) {
                        loudest[tenth] = Math.max(loudest[tenth], value);
                    }
                }
            }
        }
        return loudest;
    }

    private static void assertTone(int[] loudest, double from, double to) {
        for (int i = (int) Math.round(from * 10); i < Math.round(to * 10); i++) {
            assertTrue(loudest[i] > 10_000, "no sound at " + i / 10.0);
        }
    }

    private static void assertSilence(int[] loudest, double from, double to) {
        for (int i = (int) Math.round(from * 10); i < Math.round(to * 10); i++) {
            assertEquals(0, loudest[i], 500, "sound at " + i / 10.0);
        }
    }

    /** MKV with AAC starts before time zero, where FFmpeg cannot seek to. */
    @Test
    void startsJustAfterTheBeginningOfAnMkv() throws Exception {
        Path video = TestVideo.write(directory.resolve("video"), "matroska", FPS, 90, true, true);
        assertTone(copy(video, 0.0167, 1), 0, 1);
        assertTone(copy(video, 1, 1), 0, 1);
    }

    @Test
    void keepsSoundThatBeginsLaterThanThePicture() throws Exception {
        Path video = createVideo("mp4", 0, 1.5);
        int[] fromStart = copy(video, 0, 3);
        assertSilence(fromStart, 0, 1.4);
        assertTone(fromStart, 1.6, 3);
        assertTone(copy(video, 2, 1), 0, 1);
    }

    @Test
    void fillsAGapInTheMiddleWithSilence() throws Exception {
        int[] loudest = copy(createVideo("matroska", 1, 3), 0.5, 4);
        assertTone(loudest, 0, 0.4);
        assertSilence(loudest, 0.7, 2.3);
        assertTone(loudest, 2.7, 4);
    }
}
