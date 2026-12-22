package com.nikipo.ardupilotoverlay.videoplayer;

import org.bytedeco.ffmpeg.global.avutil;
import org.bytedeco.javacv.FFmpegFrameGrabber;
import org.bytedeco.javacv.Frame;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.ByteBuffer;
import java.nio.file.Path;

import static org.bytedeco.ffmpeg.global.swscale.SWS_AREA;

/** Decodes frames of one video file, scaled down for preview. All times start at zero. */
public final class VideoEngine {

    private static final Logger logger = LoggerFactory.getLogger(VideoEngine.class);
    private static final double DEFAULT_FRAME_RATE = 30.0;
    private static final int PREVIEW_MAX_HEIGHT = 720;

    private final Path source;
    private final FFmpegFrameGrabber grabber;
    private final double sourceAspect;
    private final double rotationDegrees;
    private final long startTimeUs;
    private boolean closed;

    /** One decoded picture as premultiplied BGRA pixels. */
    public record VideoFrame(int width, int height, byte[] pixels, double seconds) {
    }

    public VideoEngine(Path source) throws FFmpegFrameGrabber.Exception {
        this.source = source;
        int width;
        int height;
        FFmpegFrameGrabber probe = new FFmpegFrameGrabber(source.toFile());
        try {
            probe.start();
            if (!probe.hasVideo()) {
                throw new FFmpegFrameGrabber.Exception("The file contains no video");
            }
            width = probe.getImageWidth();
            height = probe.getImageHeight();
            double pixelAspect = probe.getAspectRatio() > 0 ? probe.getAspectRatio() : 1.0;
            sourceAspect = width * pixelAspect / height;
            // FFmpeg reports counterclockwise degrees; the app uses clockwise.
            rotationDegrees = Double.isFinite(probe.getDisplayRotation())
                    ? (360 - Math.round(probe.getDisplayRotation())) % 360 : 0;
        } finally {
            probe.release();
        }

        grabber = new FFmpegFrameGrabber(source.toFile());
        grabber.setVideoOption("threads", "auto");
        grabber.setPixelFormat(avutil.AV_PIX_FMT_BGRA);
        if (height > PREVIEW_MAX_HEIGHT) {
            grabber.setImageWidth(Math.max(2, width * PREVIEW_MAX_HEIGHT / height / 2 * 2));
            grabber.setImageHeight(PREVIEW_MAX_HEIGHT);
            grabber.setImageScalingFlags(SWS_AREA);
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
        Frame frame = grabber.grabImage();
        if (frame == null) {
            return null;
        }
        int rowBytes = frame.imageWidth * 4;
        byte[] pixels = new byte[rowBytes * frame.imageHeight];
        ByteBuffer image = (ByteBuffer) frame.image[0];
        for (int row = 0; row < frame.imageHeight; row++) {
            image.get(row * frame.imageStride, pixels, row * rowBytes, rowBytes);
        }
        return new VideoFrame(frame.imageWidth, frame.imageHeight, pixels,
                (frame.timestamp - startTimeUs) / 1_000_000.0);
    }

    /** Returns the frame shown at the given time, or the last one if the time is past the end. */
    public synchronized VideoFrame grabFrameAt(double requestedSeconds) throws FFmpegFrameGrabber.Exception {
        double seconds = getDuration() > 0 ? Math.min(requestedSeconds, getDuration()) : requestedSeconds;
        double frameSeconds = 1.0 / getFPS();
        VideoFrame frame = null;
        // Some formats land after the requested time, and seeking close to the
        // end can miss every frame, so retry from further back.
        for (double lead : new double[]{0, 2, 10}) {
            grabber.setTimestamp((long) (Math.max(0, seconds - lead) * 1_000_000));
            frame = decodeUntil(seconds - frameSeconds / 2);
            if (frame != null && frame.seconds() <= seconds + frameSeconds) {
                return frame;
            }
        }
        if (seconds < 10) {
            grabber.stop();
            grabber.start();
            frame = decodeUntil(seconds - frameSeconds / 2);
        }
        return frame;
    }

    /** Returns the first frame at or after the time, else the last frame, else null. */
    private VideoFrame decodeUntil(double seconds) throws FFmpegFrameGrabber.Exception {
        VideoFrame last = null;
        VideoFrame frame;
        while ((frame = grabFrame()) != null) {
            last = frame;
            if (frame.seconds() >= seconds) {
                break;
            }
        }
        return last;
    }

    public synchronized double getFPS() {
        double frameRate = grabber.getFrameRate();
        return frameRate > 0 ? frameRate : DEFAULT_FRAME_RATE;
    }

    public synchronized double getDuration() {
        return Math.max(0, grabber.getLengthInTime() / 1_000_000.0);
    }

    public Path getSource() {
        return source;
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
        try {
            grabber.release();
        } catch (FFmpegFrameGrabber.Exception e) {
            logger.warn("Failed to release {}", source, e);
        }
    }

    /** Some formats, such as MPEG-TS, do not start counting at zero. */
    static long startTimeUs(FFmpegFrameGrabber grabber) {
        long start = grabber.getFormatContext().start_time();
        return start == avutil.AV_NOPTS_VALUE ? 0 : start;
    }
}
