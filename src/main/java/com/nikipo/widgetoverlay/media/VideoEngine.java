package com.nikipo.widgetoverlay.media;

import org.bytedeco.ffmpeg.avcodec.AVPacket;
import org.bytedeco.ffmpeg.avformat.AVStream;
import org.bytedeco.ffmpeg.avutil.AVFrame;
import org.bytedeco.ffmpeg.global.avutil;
import org.bytedeco.javacv.FFmpegFrameGrabber;
import org.bytedeco.javacv.Frame;
import org.bytedeco.javacv.FrameGrabber;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;

import static org.bytedeco.ffmpeg.global.swscale.SWS_AREA;
import static org.bytedeco.ffmpeg.global.swscale.SWS_BICUBIC;

/** Decodes frames of one video file, scaled to the wanted size. All times start at zero. */
public final class VideoEngine {

    private static final Logger logger = LoggerFactory.getLogger(VideoEngine.class);
    private static final double DEFAULT_FRAME_RATE = 30.0;
    private static final int PREVIEW_MAX_HEIGHT = 720;
    /** Files with a changing frame rate may report nonsense, such as 10000. */
    private static final double MAX_FRAME_RATE = 240;
    /** Seconds, half a frame at 25 frames per second. */
    private static final double MAX_TIME_ERROR = 0.02;

    private final Path source;
    private final FFmpegFrameGrabber grabber;
    private final PixelConverter converter;
    private final int sourceHeight;
    private final double sourceAspect;
    private final double rotationDegrees;
    private final double durationSeconds;
    private final long startTimeUs;
    /** The frame after a gap that was read too early, or null. */
    private VideoFrame ahead;
    private boolean closed;

    /** One decoded picture as premultiplied BGRA pixels. */
    @SuppressWarnings("ArrayRecordComponent") // Copying the picture would be slow, and frames are never compared.
    public record VideoFrame(int width, int height, byte[] pixels, double seconds) {
    }

    /** Opens a video for preview: large ones are scaled down. */
    public VideoEngine(Path source) throws FFmpegFrameGrabber.Exception {
        this(source, 0, 0);
    }

    /** Opens a video whose frames are all scaled to this size. */
    public VideoEngine(Path source, int frameWidth, int frameHeight) throws FFmpegFrameGrabber.Exception {
        this.source = source;
        int width;
        FFmpegFrameGrabber probe = new FFmpegFrameGrabber(source.toFile());
        try {
            probe.start();
            if (!probe.hasVideo()) {
                throw new FFmpegFrameGrabber.Exception("The file contains no video");
            }
            width = probe.getImageWidth();
            sourceHeight = probe.getImageHeight();
            double pixelAspect = probe.getAspectRatio() > 0 ? probe.getAspectRatio() : 1.0;
            sourceAspect = width * pixelAspect / sourceHeight;
            // FFmpeg reports counterclockwise degrees; the app uses clockwise.
            rotationDegrees = Double.isFinite(probe.getDisplayRotation())
                    ? (360 - Math.round(probe.getDisplayRotation())) % 360 : 0;
            durationSeconds = probe.getLengthInTime() > 0 ? probe.getLengthInTime() / 1_000_000.0
                    : findDuration(probe);
        } finally {
            probe.release();
        }

        grabber = new FFmpegFrameGrabber(source.toFile());
        grabber.setVideoOption("threads", "auto");
        grabber.setImageMode(FrameGrabber.ImageMode.RAW);
        if (frameWidth > 0) {
            converter = new PixelConverter(frameWidth, frameHeight, avutil.AV_PIX_FMT_BGRA, SWS_BICUBIC);
        } else {
            int height = Math.min(sourceHeight, PREVIEW_MAX_HEIGHT);
            converter = new PixelConverter(height == sourceHeight ? width
                    : Math.max(2, width * height / sourceHeight / 2 * 2), height, avutil.AV_PIX_FMT_BGRA, SWS_AREA);
        }
        try {
            grabber.start();
        } catch (FFmpegFrameGrabber.Exception e) {
            close();
            throw e;
        }
        startTimeUs = startTimeUs(grabber);
    }

    /** Returns the next frame, or null at the end of the video. */
    public synchronized VideoFrame grabFrame() throws FFmpegFrameGrabber.Exception {
        if (closed) {
            throw new IllegalStateException("The video is closed");
        }
        if (ahead != null) {
            VideoFrame next = ahead;
            ahead = null;
            return next;
        }
        Frame frame = grabber.grabImage();
        if (frame == null) {
            return null;
        }
        byte[] pixels = converter.toBytes((AVFrame) frame.opaque);
        return new VideoFrame(converter.width(), converter.height(), pixels,
                (frame.timestamp - startTimeUs) / 1_000_000.0);
    }

    /** Returns the frame shown at the given time, or the last one if the time is past the end. */
    public synchronized VideoFrame grabFrameAt(double requestedSeconds) throws FFmpegFrameGrabber.Exception {
        double seconds = getDuration() > 0 ? Math.min(requestedSeconds, getDuration()) : requestedSeconds;
        // Stored times are rounded or uneven. Gaps make the average frame look longer than it is, so limit it.
        double timeError = Math.min(0.5 / getFPS(), MAX_TIME_ERROR);
        double earliest = seconds - timeError;
        double latest = seconds + timeError;
        if (startTimeUs < 0 && seconds < 0.1) {
            // No frame is as early as the start of such a file, and JavaCV would search for one for a long time.
            return decodeFromStart(earliest, latest);
        }
        VideoFrame frame = null;
        // JavaCV skips the frames before the time, but the one shown may have begun earlier. Some formats
        // land too late, and seeking close to the end can miss every frame. So retry from further back.
        for (double lead : new double[]{0, 2, 10}) {
            grabber.setTimestamp((long) (Math.max(0, earliest - lead) * 1_000_000));
            frame = decodeUntil(earliest, latest);
            if (frame != null && frame.seconds() <= latest) {
                return frame;
            }
        }
        return seconds < 10 ? decodeFromStart(earliest, latest) : frame;
    }

    private VideoFrame decodeFromStart(double earliest, double latest) throws FFmpegFrameGrabber.Exception {
        grabber.stop();
        grabber.start();
        return decodeUntil(earliest, latest);
    }

    /**
     * Call it after a seek. Returns the first frame between the two times. If there is none, returns the last frame
     * before them, else the first one after them, else null.
     */
    private VideoFrame decodeUntil(double earliest, double latest) throws FFmpegFrameGrabber.Exception {
        ahead = null;
        VideoFrame last = null;
        VideoFrame frame;
        while ((frame = grabFrame()) != null) {
            if (last != null && frame.seconds() > latest) {
                ahead = frame;
                break;
            }
            last = frame;
            if (frame.seconds() >= earliest) {
                break;
            }
        }
        return last;
    }

    public synchronized double getFPS() {
        double frameRate = grabber.getFrameRate();
        return frameRate > 0 && frameRate <= MAX_FRAME_RATE ? frameRate : DEFAULT_FRAME_RATE;
    }

    public double getDuration() {
        return durationSeconds;
    }

    /** Interrupted recordings do not store their length. Reads the whole file, but decodes nothing. */
    private static double findDuration(FFmpegFrameGrabber grabber) throws FFmpegFrameGrabber.Exception {
        AVStream stream = grabber.getFormatContext().streams(grabber.getVideoStream());
        long end = 0;
        AVPacket packet;
        while ((packet = grabber.grabPacket()) != null) {
            if (packet.stream_index() == stream.index() && packet.pts() != avutil.AV_NOPTS_VALUE) {
                end = Math.max(end, packet.pts() + packet.duration());
            }
        }
        return Math.max(0, end * avutil.av_q2d(stream.time_base()) - startTimeUs(grabber) / 1_000_000.0);
    }

    public Path getSource() {
        return source;
    }

    /** Height of the pictures in the file, before rotation. */
    public int getSourceHeight() {
        return sourceHeight;
    }

    /** Width divided by height, before rotation. */
    public double getSourceAspect() {
        return sourceAspect;
    }

    /** Clockwise rotation the camera stored in the file. */
    public double getRotationDegrees() {
        return rotationDegrees;
    }

    public synchronized void close() {
        if (closed) {
            return;
        }
        closed = true;
        converter.close();
        try {
            grabber.release();
        } catch (FFmpegFrameGrabber.Exception e) {
            logger.warn("Failed to release {}", source, e);
        }
    }

    /** Some formats, such as MPEG-TS, do not start counting at zero. */
    public static long startTimeUs(FFmpegFrameGrabber grabber) {
        long start = grabber.getFormatContext().start_time();
        return start == avutil.AV_NOPTS_VALUE ? 0 : start;
    }

    /** Moves to the sound at this time, or a little before it. */
    public static void seekSound(FFmpegFrameGrabber grabber, double seconds) throws FFmpegFrameGrabber.Exception {
        long target = startTimeUs(grabber) + (long) (seconds * 1_000_000);
        if (target < 0) {
            // Many MKV and WebM files start before zero, but FFmpeg cannot seek to there.
            grabber.stop();
            grabber.start();
            return;
        }
        // JavaCV counts from the start of the sound, which may be later than that of the picture. Times before
        // it would make JavaCV search backwards in small steps.
        AVStream sound = grabber.getFormatContext().streams(grabber.getAudioStream());
        long soundStart = sound.start_time() == avutil.AV_NOPTS_VALUE ? startTimeUs(grabber)
                : (long) (sound.start_time() * avutil.av_q2d(sound.time_base()) * 1_000_000);
        grabber.setAudioTimestamp(soundStart < 0 ? target - soundStart : Math.max(0, target - soundStart));
    }
}
