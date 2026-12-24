package com.nikipo.widgetoverlay.media;

import org.bytedeco.ffmpeg.global.avutil;
import org.bytedeco.javacv.FFmpegFrameGrabber;
import org.bytedeco.javacv.Frame;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.ShortBuffer;
import java.nio.file.Path;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;

/**
 * Plays a video file's sound on its own thread. Files without sound, or
 * computers without a sound device, simply play silently.
 */
final class AudioEngine {

    private static final Logger logger = LoggerFactory.getLogger(AudioEngine.class);
    private static final double BUFFER_SECONDS = 0.2;
    /** Short enough that a pause takes effect at once. */
    private static final int SILENCE_SAMPLES = 1024;
    /** Times are rounded, so shorter gaps in the sound are none. */
    private static final double MIN_GAP_SECONDS = 0.1;

    private final Path source;
    private final Thread worker = new Thread(this::run, "audio-playback");
    private volatile boolean muted;
    /** Package-private for the tests, like {@link #playFrom}. */
    volatile SourceDataLine line;

    // Guarded by this. Every play or pause gets a new request number, which
    // tells the worker that what it is doing is out of date.
    private int request;
    private boolean playing;
    private boolean disposed;
    private double startSeconds;
    private Runnable onStarted;

    AudioEngine(Path source) {
        this.source = source;
        worker.setDaemon(true);
        worker.start();
    }

    /** @param onStarted called once from another thread when sound starts, or when there is none to play */
    synchronized void play(double seconds, Runnable onStarted) {
        request++;
        playing = true;
        startSeconds = seconds;
        this.onStarted = onStarted;
        notifyAll();
    }

    void pause() {
        synchronized (this) {
            request++;
            playing = false;
        }
        SourceDataLine current = line;
        if (current != null) {
            current.stop();
            current.flush();
        }
    }

    void setMuted(boolean muted) {
        this.muted = muted;
    }

    void dispose() {
        synchronized (this) {
            disposed = true;
            notifyAll();
        }
        pause();
        try {
            worker.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void run() {
        FFmpegFrameGrabber grabber = null;
        try {
            grabber = open();
        } catch (Exception e) {
            logger.warn("Sound is unavailable for {}", source, e);
        }
        try {
            serveRequests(grabber);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            if (line != null) {
                line.close();
            }
            release(grabber);
        }
    }

    /** Returns null when the file has no sound. */
    private FFmpegFrameGrabber open() throws Exception {
        FFmpegFrameGrabber grabber = new FFmpegFrameGrabber(source.toFile());
        try {
            grabber.setSampleFormat(avutil.AV_SAMPLE_FMT_S16);
            grabber.setAudioChannels(2);
            grabber.start();
            if (!grabber.hasAudio()) {
                release(grabber);
                return null;
            }
            AudioFormat format = new AudioFormat(grabber.getSampleRate(), 16, 2, true, false);
            SourceDataLine output = AudioSystem.getSourceDataLine(format);
            int frames = (int) (format.getFrameRate() * BUFFER_SECONDS);
            output.open(format, frames * format.getFrameSize());
            line = output;
            return grabber;
        } catch (Exception e) {
            release(grabber);
            throw e;
        }
    }

    private void serveRequests(FFmpegFrameGrabber grabber) throws InterruptedException {
        int handled = 0;
        while (true) {
            double seconds;
            Runnable started;
            synchronized (this) {
                while (!disposed && (!playing || request == handled)) {
                    wait();
                }
                if (disposed) {
                    return;
                }
                handled = request;
                seconds = startSeconds;
                started = onStarted;
            }
            boolean hasStarted = false;
            if (grabber != null) {
                try {
                    hasStarted = playFrom(grabber, seconds, handled, started);
                } catch (Exception e) {
                    logger.warn("Sound playback failed for {}", source, e);
                }
            }
            if (!hasStarted) {
                started.run();
            }
        }
    }

    /** Returns whether any sound was played. */
    boolean playFrom(FFmpegFrameGrabber grabber, double seconds, int handled, Runnable started) throws Exception {
        long offset = VideoEngine.startTimeUs(grabber);
        VideoEngine.seekSound(grabber, seconds);
        line.flush();
        int frameSize = line.getFormat().getFrameSize();
        boolean hasStarted = false;
        long written = 0;
        while (true) {
            Frame frame = grabber.grabSamples();
            if (frame == null) {
                if (hasStarted) {
                    line.drain();
                }
                return hasStarted;
            }
            byte[] bytes = toBytes((ShortBuffer) frame.samples[0]);
            // The file is read in blocks, so drop samples before the target.
            double early = seconds + (double) written / frame.sampleRate - (frame.timestamp - offset) / 1_000_000.0;
            if (hasStarted && early > -MIN_GAP_SECONDS) {
                early = 0;
            }
            int skip = ((int) Math.max(0, early * frame.sampleRate)) * frameSize;
            if (skip >= bytes.length) {
                continue;
            }
            // The sound may begin later than the picture or have gaps.
            long silence = (long) Math.max(0, -early * frame.sampleRate);
            written += silence + (bytes.length - skip) / frameSize;
            while (silence > 0) {
                int count = (int) Math.min(silence, SILENCE_SAMPLES);
                if (!write(new byte[count * frameSize], 0, handled)) {
                    return hasStarted;
                }
                silence -= count;
                if (!hasStarted) {
                    hasStarted = true;
                    started.run();
                }
            }
            if (!write(bytes, skip, handled)) {
                return hasStarted;
            }
            if (!hasStarted) {
                hasStarted = true;
                started.run();
            }
        }
    }

    /** Returns false without writing when the request is out of date. */
    private boolean write(byte[] bytes, int start, int handled) {
        synchronized (this) {
            if (request != handled) {
                return false;
            }
            line.start();
        }
        line.write(bytes, start, bytes.length - start);
        return true;
    }

    private byte[] toBytes(ShortBuffer samples) {
        byte[] bytes = new byte[samples.remaining() * Short.BYTES];
        if (!muted) {
            ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().put(samples.duplicate());
        }
        return bytes;
    }

    private static void release(FFmpegFrameGrabber grabber) {
        if (grabber != null) {
            try {
                grabber.release();
            } catch (FFmpegFrameGrabber.Exception e) {
                logger.warn("Failed to release sound resources", e);
            }
        }
    }
}
