package com.nikipo.widgetoverlay.export;

import com.nikipo.widgetoverlay.export.model.OutputFormat;
import com.nikipo.widgetoverlay.media.ColorAdjustment;
import com.nikipo.widgetoverlay.media.RotatedBox;
import com.nikipo.widgetoverlay.media.VideoEngine;
import com.nikipo.widgetoverlay.media.VideoEngine.VideoFrame;
import com.nikipo.widgetoverlay.media.VideoInfo;
import com.nikipo.widgetoverlay.overlay.OverlayPainter;
import com.nikipo.widgetoverlay.project.Project;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/** Draws the finished pictures: the adjusted video with the widgets on top, as the editor shows them. */
final class FramePainter implements AutoCloseable {

    /** Files store times rounded to as much as this. */
    private static final double TIME_ROUNDING = 0.001;

    private final int width;
    private final int height;
    private final double frameSeconds;
    private final VideoInfo info;
    private final ColorAdjustment color;
    private final OverlayPainter overlay;
    /** Null when the project has no video. */
    private final VideoEngine video;
    /** Reads ahead while the current picture is drawn. */
    private final ExecutorService reading = Executors.newSingleThreadExecutor(
            task -> Thread.ofPlatform().daemon().name("video-reader").unstarted(task));
    private Future<Picture> next;
    private BufferedImage current;

    /** @param seconds time in the video */
    private record Picture(BufferedImage image, double seconds) {
    }

    FramePainter(Project project, OutputFormat output, double aspect) throws IOException {
        width = output.width();
        height = output.height();
        frameSeconds = 1 / output.frameRate();
        info = project.getVideoInfo();
        color = ColorAdjustment.of(info);
        overlay = new OverlayPainter(project.getOverlay(), project.getTelemetry(), width, height);
        if (project.getVideoFile() == null) {
            video = null;
            return;
        }
        double videoHeight = height / RotatedBox.of(aspect, info.getRotationDegrees()).height();
        video = new VideoEngine(project.getVideoFile(),
                (int) Math.max(2, Math.round(videoHeight * aspect)), (int) Math.max(2, Math.round(videoHeight)));
        next = reading.submit(() -> toPicture(video.grabFrameAt(info.getStartSeconds())));
    }

    /** Moves on to the picture of the video for this time. Times must not go back. */
    void advanceTo(double videoSeconds) throws IOException {
        // At half the frame rate every second picture lies exactly in the middle. Rounding must not decide about it.
        double latest = videoSeconds + frameSeconds / 2 - Math.min(TIME_ROUNDING, frameSeconds / 4);
        while (next != null) {
            Picture picture = Exporter.await(next);
            if (picture == null) {
                next = null;
            } else if (current == null || picture.seconds() <= latest) {
                current = picture.image();
                next = reading.submit(() -> toPicture(video.grabFrame()));
            } else {
                return;
            }
        }
    }

    /** Draws the current picture of the video and the widgets for this time. */
    void paint(BufferedImage target, double videoSeconds) {
        Graphics2D g = target.createGraphics();
        g.setColor(Color.BLACK);
        g.fillRect(0, 0, width, height);
        if (current != null) {
            paintVideo((Graphics2D) g.create());
        }
        overlay.paint(g, videoSeconds);
        g.dispose();
    }

    private void paintVideo(Graphics2D g) {
        double quarterTurns = info.getRotationDegrees() / 90;
        AffineTransform place = AffineTransform.getTranslateInstance(width / 2.0, height / 2.0);
        if (Math.abs(quarterTurns - Math.rint(quarterTurns)) < 1e-6) {
            place.quadrantRotate((int) Math.rint(quarterTurns));
        } else {
            place.rotate(Math.toRadians(info.getRotationDegrees()));
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        }
        place.translate(-current.getWidth() / 2.0, -current.getHeight() / 2.0);
        g.setComposite(AlphaComposite.SrcOver.derive((float) (info.getOpacityPercent() / 100)));
        g.drawImage(current, place, null);
        g.dispose();
    }

    private Picture toPicture(VideoFrame frame) {
        if (frame == null) {
            return null;
        }
        BufferedImage image = new BufferedImage(frame.width(), frame.height(), BufferedImage.TYPE_INT_RGB);
        int[] pixels = ((DataBufferInt) image.getRaster().getDataBuffer()).getData();
        ByteBuffer.wrap(frame.pixels()).order(ByteOrder.LITTLE_ENDIAN).asIntBuffer().get(pixels);
        color.apply(pixels);
        return new Picture(image, frame.seconds());
    }

    @Override
    public void close() {
        reading.shutdown();
        if (video != null) {
            video.close();
        }
    }
}
