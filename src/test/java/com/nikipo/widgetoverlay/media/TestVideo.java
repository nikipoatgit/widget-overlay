package com.nikipo.widgetoverlay.media;

import org.bytedeco.ffmpeg.avcodec.AVPacket;
import org.bytedeco.ffmpeg.avformat.AVStream;
import org.bytedeco.ffmpeg.global.avcodec;
import org.bytedeco.javacv.FFmpegFrameGrabber;
import org.bytedeco.javacv.FFmpegFrameRecorder;
import org.bytedeco.javacv.Frame;

import java.nio.ByteBuffer;
import java.nio.ShortBuffer;
import java.nio.file.Path;

/** Creates small videos for tests. */
public final class TestVideo {

    public static final int SAMPLE_RATE = 48_000;
    private static final int WIDTH = 64;
    private static final int HEIGHT = 48;

    private TestVideo() {
    }

    /**
     * Frames get steadily brighter, and every 45th is a keyframe.
     *
     * @param format   name of the format in FFmpeg
     * @param sound    whether there is a loud tone from start to end
     * @param complete false for a file without a length, as a camera that lost its power leaves behind
     */
    public static Path write(Path file, String format, double fps, int frames, boolean sound, boolean complete)
            throws Exception {
        try (FFmpegFrameRecorder recorder = new FFmpegFrameRecorder(file.toFile(), WIDTH, HEIGHT, sound ? 2 : 0)) {
            recorder.setFormat(format);
            recorder.setVideoCodec(avcodec.AV_CODEC_ID_MPEG4);
            recorder.setFrameRate(fps);
            recorder.setGopSize(45);
            recorder.setAudioCodec(avcodec.AV_CODEC_ID_AAC);
            recorder.setSampleRate(SAMPLE_RATE);
            if (!complete) {
                recorder.setOption("live", "1");
            }
            recorder.start();
            for (int i = 0; i < frames; i++) {
                Frame frame = new Frame(WIDTH, HEIGHT, Frame.DEPTH_UBYTE, 3);
                ByteBuffer pixels = (ByteBuffer) frame.image[0];
                while (pixels.hasRemaining()) {
                    pixels.put((byte) (i * 2));
                }
                pixels.flip();
                recorder.record(frame);
                if (sound) {
                    short[] samples = new short[2 * (int) (SAMPLE_RATE / fps)];
                    for (int s = 0; s < samples.length; s++) {
                        samples[s] = (short) (20_000 * Math.sin(Math.floorDiv(s, 2) * 0.1));
                    }
                    recorder.recordSamples(SAMPLE_RATE, 2, ShortBuffer.wrap(samples));
                }
            }
        }
        return file;
    }

    /** Copies a video without the sound or the pictures (an AVMEDIA_TYPE) between two times. */
    public static Path cut(Path source, Path target, String format, int mediaType, double from, double to)
            throws Exception {
        try (FFmpegFrameGrabber grabber = new FFmpegFrameGrabber(source.toFile())) {
            grabber.start();
            try (FFmpegFrameRecorder recorder = new FFmpegFrameRecorder(target.toFile(), WIDTH, HEIGHT, 2)) {
                recorder.setFormat(format);
                recorder.start(grabber.getFormatContext());
                AVPacket packet;
                while ((packet = grabber.grabPacket()) != null) {
                    AVStream stream = grabber.getFormatContext().streams(packet.stream_index());
                    double seconds = packet.pts() * (double) stream.time_base().num() / stream.time_base().den();
                    if (stream.codecpar().codec_type() != mediaType || seconds < from || seconds >= to) {
                        recorder.recordPacket(packet);
                    }
                }
            }
        }
        return target;
    }
}
