package com.nikipo.widgetoverlay.export;

import com.nikipo.widgetoverlay.media.VideoEngine;
import org.bytedeco.ffmpeg.global.avutil;
import org.bytedeco.javacv.FFmpegFrameGrabber;
import org.bytedeco.javacv.Frame;

import java.io.IOException;
import java.nio.FloatBuffer;
import java.nio.file.Path;

/** Copies the sound of the trimmed part of a video, step by step along with the pictures. */
final class SoundTrack implements AutoCloseable {

    static final int CHANNELS = 2;
    /** The usual rate of videos. All sound is converted to it. */
    static final int SAMPLE_RATE = 48_000;

    private final FFmpegFrameGrabber grabber;
    private final double startSeconds;
    /** Samples per channel written so far. */
    private long written;
    /** Samples per channel of silence to write before the pending ones. */
    private long silence;
    /** Read but not written yet, or null at the end. */
    private FloatBuffer pending;

    /** Returns null when the video has no sound. */
    static SoundTrack open(Path video, double startSeconds) throws FFmpegFrameGrabber.Exception {
        FFmpegFrameGrabber grabber = new FFmpegFrameGrabber(video.toFile());
        grabber.setSampleFormat(avutil.AV_SAMPLE_FMT_FLT);
        grabber.setAudioChannels(CHANNELS);
        grabber.setSampleRate(SAMPLE_RATE);
        try {
            grabber.start();
            if (grabber.hasAudio()) {
                return new SoundTrack(grabber, startSeconds);
            }
        } catch (FFmpegFrameGrabber.Exception e) {
            grabber.release();
            throw e;
        }
        grabber.release();
        return null;
    }

    private SoundTrack(FFmpegFrameGrabber grabber, double startSeconds) throws FFmpegFrameGrabber.Exception {
        this.grabber = grabber;
        this.startSeconds = startSeconds;
        if (startSeconds > 0) {
            VideoEngine.seekSound(grabber, startSeconds);
        }
        read();
    }

    /** Writes the sound from where it stopped up to this time after the start. */
    void copyTo(VideoEncoder encoder, double seconds) throws IOException {
        long end = Math.round(seconds * SAMPLE_RATE);
        while (written < end && pending != null) {
            if (silence > 0) {
                int count = (int) Math.min(Math.min(silence, SAMPLE_RATE), end - written);
                encoder.writeSound(FloatBuffer.allocate(count * CHANNELS));
                silence -= count;
                written += count;
                continue;
            }
            int count = (int) Math.min(pending.remaining() / CHANNELS, end - written);
            FloatBuffer part = pending.slice(pending.position(), count * CHANNELS);
            encoder.writeSound(part);
            pending.position(pending.position() + count * CHANNELS);
            written += count;
            if (!pending.hasRemaining()) {
                read();
            }
        }
    }

    /** Reads the next block, without what lies before the start. A gap before it becomes silence. */
    private void read() throws FFmpegFrameGrabber.Exception {
        long offset = VideoEngine.startTimeUs(grabber);
        Frame frame;
        while ((frame = grabber.grabSamples()) != null) {
            FloatBuffer samples = (FloatBuffer) frame.samples[0];
            int count = samples.remaining() / CHANNELS;
            double seconds = (frame.timestamp - offset) / 1_000_000.0 - startSeconds;
            long early = written - Math.round(seconds * SAMPLE_RATE);
            if (written > 0 && early > -SAMPLE_RATE / 10) {
                // Times are rounded, so small differences are no gaps.
                early = 0;
            }
            if (early < count) {
                int skip = (int) Math.max(0, early);
                silence = Math.max(0, -early);
                pending = copy(samples, skip, count - skip);
                return;
            }
        }
        pending = null;
    }

    private static FloatBuffer copy(FloatBuffer samples, int skip, int count) {
        float[] block = new float[count * CHANNELS];
        samples.duplicate().position(samples.position() + skip * CHANNELS).get(block);
        return FloatBuffer.wrap(block);
    }

    @Override
    public void close() throws FFmpegFrameGrabber.Exception {
        grabber.release();
    }
}
