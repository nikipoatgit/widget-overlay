package com.nikipo.ardupilotoverlay.export;

import com.nikipo.ardupilotoverlay.export.model.Processor;
import org.bytedeco.ffmpeg.avcodec.AVCodecContext;
import org.bytedeco.ffmpeg.avutil.AVBufferRef;
import org.bytedeco.ffmpeg.avutil.AVFrame;
import org.bytedeco.ffmpeg.avutil.AVHWFramesContext;
import org.bytedeco.javacpp.Loader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.bytedeco.ffmpeg.global.avutil.*;

/**
 * Intel or AMD graphics on Linux, built into the processor or on a card. They are used through VAAPI, which
 * encodes pictures from the memory of the graphics unit.
 */
public final class VaapiDevice implements AutoCloseable {

    private static final Logger logger = LoggerFactory.getLogger(VaapiDevice.class);
    private static final boolean LINUX = Loader.getPlatform().startsWith("linux");
    private static final Path DEVICES = Path.of("/sys/class/drm");
    /** Pictures that the encoder may keep at the same time. */
    private static final int POOL_SIZE = 20;

    private final AVBufferRef device;
    private AVBufferRef frames;

    /**
     * FFmpeg brings an old version of this library, which cannot load the drivers of current systems. To get
     * the version of the system, this must be called before anything else uses FFmpeg.
     */
    public static void loadSystemLibrary() {
        if (!LINUX) {
            return;
        }
        for (String library : List.of("libva.so.2", "libva-drm.so.2")) {
            try {
                Loader.loadGlobal(library);
            } catch (UnsatisfiedLinkError e) {
                logger.info("{} is not installed", library);
            }
        }
    }

    /** Whether the processor is used in this way on this computer. */
    public static boolean isUsedFor(Processor processor) {
        return LINUX && (processor == Processor.INTEL || processor == Processor.AMD);
    }

    /** Whether the computer has such graphics, even if their driver is missing. */
    static boolean exists(Processor processor) {
        return isUsedFor(processor) && !nodes(processor).isEmpty();
    }

    private static List<String> nodes(Processor processor) {
        String vendor = processor == Processor.INTEL ? "0x8086" : "0x1002";
        try (Stream<Path> devices = Files.list(DEVICES)) {
            return devices.filter(path -> path.getFileName().toString().startsWith("renderD"))
                    .filter(path -> vendor.equals(vendor(path)))
                    .map(path -> "/dev/dri/" + path.getFileName()).sorted().toList();
        } catch (IOException e) {
            return List.of();
        }
    }

    private static String vendor(Path device) {
        try {
            return Files.readString(device.resolve("device/vendor")).strip();
        } catch (IOException e) {
            return "";
        }
    }

    VaapiDevice(Processor processor) throws IOException {
        for (String node : nodes(processor)) {
            AVBufferRef opened = new AVBufferRef();
            if (av_hwdevice_ctx_create(opened, AV_HWDEVICE_TYPE_VAAPI, node, null, 0) >= 0) {
                device = opened;
                return;
            }
        }
        throw new IOException("No driver for " + processor);
    }

    /** Tells the encoder to take its pictures from this device. Its size must be set. */
    void connect(AVCodecContext codec) {
        frames = av_hwframe_ctx_alloc(device);
        new AVHWFramesContext(frames.data()).format(AV_PIX_FMT_VAAPI).sw_format(AV_PIX_FMT_NV12)
                .width(codec.width()).height(codec.height()).initial_pool_size(POOL_SIZE);
        // If this fails, opening the encoder fails as well.
        av_hwframe_ctx_init(frames);
        codec.pix_fmt(AV_PIX_FMT_VAAPI);
        codec.hw_frames_ctx(av_buffer_ref(frames));
    }

    /** @return a copy of the picture in the memory of the graphics unit, to be freed */
    AVFrame upload(AVFrame picture) throws IOException {
        AVFrame copy = av_frame_alloc();
        if (av_hwframe_get_buffer(frames, copy, 0) < 0 || av_hwframe_transfer_data(copy, picture, 0) < 0) {
            av_frame_free(copy);
            throw new IOException("Cannot copy the picture to the graphics unit");
        }
        av_frame_copy_props(copy, picture);
        return copy;
    }

    @Override
    public void close() {
        if (frames != null) {
            av_buffer_unref(frames);
        }
        av_buffer_unref(device);
    }
}
