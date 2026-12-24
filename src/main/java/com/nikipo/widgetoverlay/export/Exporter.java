package com.nikipo.widgetoverlay.export;

import com.nikipo.widgetoverlay.export.model.OutputFormat;
import com.nikipo.widgetoverlay.export.model.Processor;
import com.nikipo.widgetoverlay.export.model.VideoCodec;
import com.nikipo.widgetoverlay.media.RotatedBox;
import com.nikipo.widgetoverlay.media.VideoEngine;
import com.nikipo.widgetoverlay.media.VideoInfo;
import com.nikipo.widgetoverlay.project.Project;
import com.nikipo.widgetoverlay.util.FileUtility;

import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.BooleanSupplier;

/** Exports a project as a video file. The project must not change meanwhile. */
public final class Exporter {

    private static final double ASPECT_WITHOUT_VIDEO = 16 / 9.0;
    private static final int HEIGHT_WITHOUT_VIDEO = 1080;
    private static final double FRAME_RATE_WITHOUT_VIDEO = 30;

    /** Told how many of all pictures are done, from the exporting thread. */
    public interface Progress {
        void update(int done, int all);
    }

    private final Project project;
    private final double aspect;
    private final OutputFormat output;
    private final double startSeconds;
    private final double lengthSeconds;

    /** @param video the opened video of the project, or null */
    public Exporter(Project project, VideoEngine video) {
        this.project = project;
        VideoInfo info = project.getVideoInfo();
        aspect = video == null ? ASPECT_WITHOUT_VIDEO : video.getSourceAspect();
        output = project.getExport().output(
                RotatedBox.of(aspect, video == null ? 0 : info.getRotationDegrees()),
                video == null ? HEIGHT_WITHOUT_VIDEO : video.getSourceHeight(),
                video == null ? FRAME_RATE_WITHOUT_VIDEO : video.getFPS());
        startSeconds = video == null ? 0 : info.getStartSeconds();
        lengthSeconds = video == null ? project.getTelemetry().getDurationSeconds()
                : info.getEndSeconds() - info.getStartSeconds();
    }

    public OutputFormat output() {
        return output;
    }

    public double lengthSeconds() {
        return lengthSeconds;
    }

    /** The processors that can use the codec on this computer, the fastest first. Slow when called first. */
    public static List<Processor> availableProcessors(VideoCodec codec) {
        return VideoEncoder.available(codec);
    }

    /** Graphics of this computer that would work with their driver. Slow when called first. */
    public static List<Processor> processorsWithoutDriver() {
        return VideoEncoder.withoutDriver();
    }

    /**
     * Writes the video. The file only appears when it is complete.
     *
     * @throws CancellationException if cancelled returned true
     */
    public void export(Path file, Progress progress, BooleanSupplier cancelled) throws IOException {
        if (project.getVideoFile() != null && Files.exists(file) && Files.isSameFile(file, project.getVideoFile())) {
            throw new IOException("Choose another name. The export must not replace the original video.");
        }
        Path unfinished = file.resolveSibling(file.getFileName() + ".part");
        boolean complete = false;
        try {
            createEmpty(unfinished);
            write(unfinished, progress, cancelled);
            // Finishing the file can take long, and the user may cancel meanwhile.
            if (cancelled.getAsBoolean()) {
                throw new CancellationException();
            }
            complete = true;
        } finally {
            if (!complete) {
                VideoEncoder.deleteQuietly(unfinished);
            }
        }
        rename(unfinished, file);
    }

    /** Finds out before anything else whether the folder can be used. */
    private static void createEmpty(Path file) throws IOException {
        try {
            Files.newOutputStream(file).close();
        } catch (IOException e) {
            throw new IOException("Cannot write to this folder. Choose another one.", e);
        }
    }

    /** Windows cannot replace a file that is open in a player. The new video then gets another name. */
    private static void rename(Path complete, Path file) throws IOException {
        try {
            Files.move(complete, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            Path free = freeName(file);
            Files.move(complete, free);
            throw new IOException(file.getFileName() + " could not be replaced. It may be open in another program. "
                    + "The new video was saved as " + free.getFileName() + ".", e);
        }
    }

    /** The first unused name of the form "name (2).mp4". */
    private static Path freeName(Path file) {
        String name = FileUtility.getFileNameWithoutExtension(file);
        String extension = file.getFileName().toString().substring(name.length());
        int number = 2;
        Path free;
        do {
            free = file.resolveSibling(name + " (" + number++ + ")" + extension);
        } while (Files.exists(free));
        return free;
    }

    private void write(Path file, Progress progress, BooleanSupplier cancelled) throws IOException {
        int frames = (int) Math.max(1, Math.round(lengthSeconds * output.frameRate()));
        // Reading, drawing and encoding overlap: while one picture is encoded, the next one is drawn.
        ExecutorService encoding = Executors.newSingleThreadExecutor(
                task -> Thread.ofPlatform().daemon().name("video-encoder").unstarted(task));
        try (FramePainter painter = new FramePainter(project, output, aspect);
             SoundTrack sound = openSound();
             VideoEncoder encoder = VideoEncoder.open(file, project.getExport(), output, sound != null)) {
            BufferedImage[] canvases = {createCanvas(), createCanvas()};
            Future<?> encoded = null;
            try {
                for (int i = 0; i < frames; i++) {
                    if (cancelled.getAsBoolean()) {
                        throw new CancellationException();
                    }
                    double seconds = i / output.frameRate();
                    BufferedImage canvas = canvases[i % 2];
                    painter.advanceTo(startSeconds + seconds);
                    painter.paint(canvas, startSeconds + seconds);
                    if (encoded != null) {
                        await(encoded);
                    }
                    double soundEnd = Math.min(lengthSeconds, (i + 1) / output.frameRate());
                    encoded = encoding.submit(() -> {
                        encoder.writePicture(((DataBufferInt) canvas.getRaster().getDataBuffer()).getData());
                        if (sound != null) {
                            sound.copyTo(encoder, soundEnd);
                        }
                        return null;
                    });
                    progress.update(i + 1, frames);
                }
            } finally {
                // The encoder must not be closed while it is still working.
                if (encoded != null) {
                    await(encoded);
                }
            }
            encoder.finish();
        } finally {
            encoding.shutdown();
        }
    }

    private SoundTrack openSound() throws IOException {
        return project.getVideoFile() == null || project.getVideoInfo().isMuted() ? null
                : SoundTrack.open(project.getVideoFile(), startSeconds);
    }

    private BufferedImage createCanvas() {
        return new BufferedImage(output.width(), output.height(), BufferedImage.TYPE_INT_RGB);
    }

    /** The result of work on another thread. */
    static <T> T await(Future<T> task) throws IOException {
        try {
            return task.get();
        } catch (ExecutionException e) {
            throw new IOException(e.getCause().getMessage(), e.getCause());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new CancellationException();
        }
    }
}
