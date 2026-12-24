package com.nikipo.widgetoverlay.export;

import com.nikipo.widgetoverlay.export.model.OutputFormat;
import com.nikipo.widgetoverlay.media.VideoInfo;
import com.nikipo.widgetoverlay.project.Project;
import org.bytedeco.ffmpeg.global.avcodec;
import org.bytedeco.ffmpeg.global.avutil;
import org.bytedeco.javacv.FFmpegFrameRecorder;
import org.bytedeco.javacv.Frame;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.awt.image.BufferedImage;
import java.nio.ByteBuffer;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FramePainterTest {

    private static final int WIDTH = 320;
    private static final int HEIGHT = 180;
    private static final int PICTURES = 30;
    /** The grey level of a picture is its number times this. */
    private static final int GREY_STEP = 8;

    @TempDir
    Path directory;

    /** Every second picture lies exactly between two exported ones, and MKV rounds times to milliseconds. */
    @Test
    void halvingTheFrameRateLeavesOutEverySecondPicture() throws Exception {
        assertEquals(IntStream.range(0, 15).map(i -> i * 2).boxed().toList(), usedPictures(60, 30));
    }

    @Test
    void usesEveryPictureAtTheSameFrameRate() throws Exception {
        assertEquals(IntStream.range(0, PICTURES).boxed().toList(), usedPictures(60, 60));
    }

    /** The numbers of the pictures of the video that are drawn. */
    private List<Integer> usedPictures(int videoRate, int exportRate) throws Exception {
        Path video = directory.resolve("numbered.mkv");
        writeNumberedVideo(video, videoRate);
        Project project = new Project(video);
        project.setVideoInfo(new VideoInfo(PICTURES / (double) videoRate));
        List<Integer> used = new ArrayList<>();
        OutputFormat output = new OutputFormat(WIDTH, HEIGHT, exportRate, 1_000_000);
        try (FramePainter painter = new FramePainter(project, output, WIDTH / (double) HEIGHT)) {
            BufferedImage canvas = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
            for (int i = 0; i < PICTURES * exportRate / videoRate; i++) {
                double seconds = i / (double) exportRate;
                painter.advanceTo(seconds);
                painter.paint(canvas, seconds);
                // The conversion of colours changes green the least.
                int green = canvas.getRGB(0, 0) >> 8 & 0xFF;
                used.add((int) Math.round(green / (double) GREY_STEP));
            }
        }
        return used;
    }

    private static void writeNumberedVideo(Path file, int frameRate) throws Exception {
        try (FFmpegFrameRecorder recorder = new FFmpegFrameRecorder(file.toFile(), WIDTH, HEIGHT, 0)) {
            recorder.setFormat("matroska");
            // Lossless, so that the grey levels stay exact.
            recorder.setVideoCodec(avcodec.AV_CODEC_ID_FFV1);
            recorder.setPixelFormat(avutil.AV_PIX_FMT_YUV420P);
            recorder.setFrameRate(frameRate);
            recorder.start();
            for (int i = 0; i < PICTURES; i++) {
                Frame frame = new Frame(WIDTH, HEIGHT, Frame.DEPTH_UBYTE, 3);
                byte[] grey = new byte[frame.image[0].capacity()];
                Arrays.fill(grey, (byte) (i * GREY_STEP));
                ((ByteBuffer) frame.image[0]).put(0, grey);
                recorder.record(frame);
            }
        }
    }
}
