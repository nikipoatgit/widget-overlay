package com.nikipo.widgetoverlay.export;

import com.nikipo.widgetoverlay.export.model.ExportSettings;
import com.nikipo.widgetoverlay.export.model.FileFormat;
import com.nikipo.widgetoverlay.export.model.Processor;
import com.nikipo.widgetoverlay.export.model.VideoCodec;
import com.nikipo.widgetoverlay.media.VideoEngine;
import com.nikipo.widgetoverlay.media.VideoEngine.VideoFrame;
import com.nikipo.widgetoverlay.media.VideoInfo;
import com.nikipo.widgetoverlay.overlay.model.WidgetInstance;
import com.nikipo.widgetoverlay.project.Project;
import com.nikipo.widgetoverlay.telemetry.Telemetry;
import com.nikipo.widgetoverlay.telemetry.TelemetryCapability;
import org.bytedeco.ffmpeg.global.avcodec;
import org.bytedeco.ffmpeg.global.avutil;
import org.bytedeco.javacv.FFmpegFrameGrabber;
import org.bytedeco.javacv.FFmpegFrameRecorder;
import org.bytedeco.javacv.Frame;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ShortBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CancellationException;

import static org.junit.jupiter.api.Assertions.*;

class ExporterTest {

    private static final int WIDTH = 320;
    private static final int HEIGHT = 180;
    private static final int FPS = 30;
    private static final int SAMPLE_RATE = 44_100;
    /** Blue, green, red. The left half of the picture has this colour, the right half is black. */
    private static final int[] COLOR = {40, 90, 200};

    @TempDir
    Path directory;

    private Project project;

    @BeforeEach
    void createProject() throws Exception {
        Path video = directory.resolve("video.mp4");
        writeVideo(video);
        project = new Project(video);
        project.setVideoInfo(new VideoInfo(3));
        Telemetry telemetry = new Telemetry();
        telemetry.add(TelemetryCapability.RELATIVE_ALTITUDE, telemetry.relativeAltitude, 0, 12f);
        telemetry.add(TelemetryCapability.RELATIVE_ALTITUDE, telemetry.relativeAltitude, 2_000_000, 80f);
        project.setTelemetry(telemetry);
        project.getExport().setProcessor(Processor.CPU);
    }

    /** Three seconds; silent in the first second, then a loud tone. */
    private static void writeVideo(Path file) throws Exception {
        try (FFmpegFrameRecorder recorder = new FFmpegFrameRecorder(file.toFile(), WIDTH, HEIGHT, 2)) {
            recorder.setFormat("mp4");
            recorder.setVideoCodec(avcodec.AV_CODEC_ID_MPEG4);
            recorder.setVideoBitrate(4_000_000);
            recorder.setFrameRate(FPS);
            recorder.setAudioCodec(avcodec.AV_CODEC_ID_AAC);
            recorder.setSampleRate(SAMPLE_RATE);
            recorder.start();
            for (int i = 0; i < 3 * FPS; i++) {
                Frame frame = new Frame(WIDTH, HEIGHT, Frame.DEPTH_UBYTE, 3);
                ByteBuffer pixels = (ByteBuffer) frame.image[0];
                for (int y = 0; y < HEIGHT; y++) {
                    for (int x = 0; x < WIDTH * 3; x++) {
                        pixels.put(y * frame.imageStride + x, (byte) (x < WIDTH / 2 * 3 ? COLOR[x % 3] : 0));
                    }
                }
                recorder.record(frame);
                short[] samples = new short[SAMPLE_RATE / FPS * 2];
                for (int s = 0; i >= FPS && s < samples.length; s++) {
                    int moment = s / 2;
                    samples[s] = (short) (20_000 * Math.sin(moment * 0.1));
                }
                recorder.recordSamples(SAMPLE_RATE, 2, ShortBuffer.wrap(samples));
            }
        }
    }

    private Path export(String name) throws IOException {
        Path file = directory.resolve(name);
        VideoEngine engine = new VideoEngine(project.getVideoFile());
        try {
            new Exporter(project, engine).export(file, (done, all) -> {}, () -> false);
        } finally {
            engine.close();
        }
        return file;
    }

    private static VideoFrame frameAt(Path file, double seconds) throws Exception {
        VideoEngine engine = new VideoEngine(file);
        try {
            return engine.grabFrameAt(seconds);
        } finally {
            engine.close();
        }
    }

    private static void assertColor(int[] expected, VideoFrame frame, double x, double y) {
        int index = (((int) (y * frame.height())) * frame.width() + (int) (x * frame.width())) * 4;
        for (int channel = 0; channel < 3; channel++) {
            assertEquals(expected[channel], frame.pixels()[index + channel] & 0xFF, 6, "channel " + channel);
        }
    }

    /** Loudest sample from this second on, for a tenth of a second. */
    private static int loudness(Path file, double seconds) throws Exception {
        int loudest = 0;
        try (FFmpegFrameGrabber grabber = new FFmpegFrameGrabber(file.toFile())) {
            grabber.setSampleFormat(avutil.AV_SAMPLE_FMT_S16);
            grabber.start();
            Frame frame;
            while ((frame = grabber.grabSamples()) != null) {
                if (frame.timestamp >= seconds * 1_000_000 && frame.timestamp < (seconds + 0.1) * 1_000_000) {
                    ShortBuffer samples = (ShortBuffer) frame.samples[0];
                    while (samples.hasRemaining()) {
                        loudest = Math.max(loudest, Math.abs(samples.get()));
                    }
                }
            }
        }
        return loudest;
    }

    @ParameterizedTest
    @EnumSource(FileFormat.class)
    void everyFormatAndCodecGivesAPlayableVideo(FileFormat format) throws Exception {
        project.getVideoInfo().setEndSeconds(1.5);
        project.getExport().setFormat(format);
        for (VideoCodec codec : format.codecs()) {
            project.getExport().setCodec(codec);
            Path file = export(codec.name() + "." + format.extension());
            try (FFmpegFrameGrabber grabber = new FFmpegFrameGrabber(file.toFile())) {
                grabber.start();
                assertEquals(1.5, grabber.getLengthInTime() / 1e6, 0.1, codec.name());
                assertEquals(FPS, grabber.getVideoFrameRate(), 0.01, codec.name());
                assertTrue(grabber.hasAudio(), codec.name());
            }
            assertColor(COLOR, frameAt(file, 1), 0.25, 0.5);
            assertEquals((int) Math.round(1.5 * FPS), countFrames(file), codec.name());
        }
    }

    private static int countFrames(Path file) throws Exception {
        VideoEngine engine = new VideoEngine(file);
        try {
            int count = 0;
            while (engine.grabFrame() != null) {
                count++;
            }
            return count;
        } finally {
            engine.close();
        }
    }

    @Test
    void trimsPictureAndSoundTogether() throws Exception {
        project.getVideoInfo().setStartSeconds(0.5);
        project.getVideoInfo().setEndSeconds(2);
        Path file = export("trimmed.mp4");
        assertEquals(45, countFrames(file));
        // The tone starts at 1 s of the original.
        assertTrue(loudness(file, 0.3) < 500);
        assertTrue(loudness(file, 0.6) > 10_000);
    }

    /** Tests what this computer has: at least the processor, and graphics if there are any. */
    @Test
    void everyOfferedProcessorEncodesTheSamePicture() throws Exception {
        List<Processor> processors = Exporter.availableProcessors(VideoCodec.H264);
        assertTrue(processors.contains(Processor.CPU));
        project.getExport().setResolution(ExportSettings.Resolution.HD);
        for (Processor processor : processors) {
            project.getExport().setProcessor(processor);
            VideoFrame frame = frameAt(export(processor.name() + ".mp4"), 1);
            assertColor(COLOR, frame, 0.25, 0.9);
        }
    }

    @Test
    void repeatsPicturesForAHigherFrameRate() throws Exception {
        project.getVideoInfo().setEndSeconds(1);
        project.getExport().setFrameRate(144);
        VideoEngine exported = new VideoEngine(export("fast.mp4"));
        try {
            assertEquals(144, exported.getFPS(), 0.01);
            assertEquals(1, exported.getDuration(), 0.02);
        } finally {
            exported.close();
        }
    }

    @Test
    void leavesOutTheSoundOfAMutedVideo() throws Exception {
        project.getVideoInfo().setMuted(true);
        try (FFmpegFrameGrabber grabber = new FFmpegFrameGrabber(export("muted.mp4").toFile())) {
            grabber.start();
            assertFalse(grabber.hasAudio());
        }
    }

    @Test
    void turnsTheVideoButNotTheWidgets() throws Exception {
        project.getVideoInfo().setRotationDegrees(90);
        VideoFrame frame = frameAt(export("turned.mp4"), 1);
        assertEquals(HEIGHT, frame.width());
        assertEquals(WIDTH, frame.height());
        // Turned clockwise, the left half is at the top.
        assertColor(COLOR, frame, 0.5, 0.25);
        assertColor(new int[3], frame, 0.5, 0.75);
    }

    @Test
    void drawsWidgetsInTheChosenResolution() throws Exception {
        WidgetInstance widget = new WidgetInstance("w", TelemetryCapability.RELATIVE_ALTITUDE);
        widget.setX(1);
        project.getOverlay().addTop(widget);
        project.getExport().setResolution(ExportSettings.Resolution.HD);
        VideoFrame with = frameAt(export("with.mp4"), 1);
        widget.setVisible(false);
        VideoFrame without = frameAt(export("without.mp4"), 1);
        assertEquals(720, with.height());
        assertColor(COLOR, with, 0.25, 0.5);
        assertFalse(Arrays.equals(with.pixels(), without.pixels()));
        assertColor(new int[3], without, 0.9, 0.5);
    }

    @Test
    void exportsTelemetryWithoutAVideo() throws Exception {
        project.setVideoFile(null);
        Path file = directory.resolve("telemetry.mp4");
        Exporter exporter = new Exporter(project, null);
        exporter.export(file, (done, all) -> assertEquals(60, all), () -> false);
        assertEquals(1080, exporter.output().height());
        assertEquals(60, countFrames(file));
    }

    @Test
    void cancellingKeepsAnOlderFileAndLeavesNothingElse() throws Exception {
        Path file = Files.writeString(directory.resolve("export.mp4"), "older");
        int[] done = new int[1];
        VideoEngine engine = new VideoEngine(project.getVideoFile());
        try {
            assertThrows(CancellationException.class, () -> new Exporter(project, engine)
                    .export(file, (count, all) -> done[0] = count, () -> done[0] == 10));
        } finally {
            engine.close();
        }
        assertEquals("older", Files.readString(file));
        try (var files = Files.list(directory)) {
            assertEquals(2, files.count(), "only the video and the older file");
        }
    }

    @Test
    void cancellingAfterTheLastPictureKeepsAnOlderFile() throws Exception {
        Path file = Files.writeString(directory.resolve("export.mp4"), "older");
        boolean[] cancelled = new boolean[1];
        VideoEngine engine = new VideoEngine(project.getVideoFile());
        try {
            assertThrows(CancellationException.class, () -> new Exporter(project, engine)
                    .export(file, (done, all) -> cancelled[0] = done == all, () -> cancelled[0]));
        } finally {
            engine.close();
        }
        assertEquals("older", Files.readString(file));
        assertFalse(Files.exists(directory.resolve("export.mp4.part")));
    }

    @Test
    void keepsTheNewVideoWhenTheOldFileCannotBeReplaced() throws Exception {
        // Like a file that is open in a player on Windows, a folder with content cannot be replaced.
        Files.writeString(Files.createDirectory(directory.resolve("export.mp4")).resolve("content"), "");
        Files.writeString(directory.resolve("export (2).mp4"), "other");
        IOException failure = assertThrows(IOException.class, () -> export("export.mp4"));
        assertTrue(failure.getMessage().contains("export (3).mp4"), failure.getMessage());
        assertEquals(3 * FPS, countFrames(directory.resolve("export (3).mp4")));
        assertEquals("other", Files.readString(directory.resolve("export (2).mp4")));
        assertFalse(Files.exists(directory.resolve("export.mp4.part")));
    }

    @Test
    void saysWhenTheFolderCannotBeWrittenTo() {
        IOException failure = assertThrows(IOException.class, () -> export("missing/export.mp4"));
        assertEquals("Cannot write to this folder. Choose another one.", failure.getMessage());
    }

    @Test
    void neverReplacesTheOriginalVideo() throws Exception {
        long size = Files.size(project.getVideoFile());
        assertThrows(IOException.class, () -> export("video.mp4"));
        assertEquals(size, Files.size(project.getVideoFile()));
    }
}
