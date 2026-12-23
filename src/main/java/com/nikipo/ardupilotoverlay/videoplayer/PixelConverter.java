package com.nikipo.ardupilotoverlay.videoplayer;

import org.bytedeco.ffmpeg.avutil.AVFrame;
import org.bytedeco.ffmpeg.global.avutil;
import org.bytedeco.ffmpeg.swscale.SwsContext;
import org.bytedeco.javacpp.BytePointer;

import static org.bytedeco.ffmpeg.global.swscale.*;

/**
 * Scales pictures and converts their pixel format on all processor cores. Unlike the conversion built into
 * JavaCV, it respects the colour standard of the video, so colours do not shift. RGB pictures become BT.709.
 */
public final class PixelConverter implements AutoCloseable {

    private static final int FULL_STRENGTH = 1 << 16;
    private static final int HD_HEIGHT = 720;

    private final int width;
    private final int height;
    private final int format;
    private final int scaling;
    private final AVFrame target;
    private final BytePointer packed;
    private SwsContext context;
    private int sourceWidth;
    private int sourceHeight;
    private int sourceFormat;

    /** @param scaling one of the SWS constants of FFmpeg */
    public PixelConverter(int width, int height, int format, int scaling) {
        this.width = width;
        this.height = height;
        this.format = format;
        this.scaling = scaling;
        target = createFrame(width, height, format);
        packed = new BytePointer(avutil.av_image_get_buffer_size(format, width, height, 1));
    }

    public static AVFrame createFrame(int width, int height, int format) {
        AVFrame frame = avutil.av_frame_alloc();
        frame.width(width);
        frame.height(height);
        frame.format(format);
        if (avutil.av_frame_get_buffer(frame, 0) < 0) {
            throw new IllegalStateException("Not enough memory for a picture of " + width + " x " + height);
        }
        return frame;
    }

    public int width() { return width; }
    public int height() { return height; }

    /** The result belongs to the converter and is only valid until the next call. */
    public AVFrame convert(AVFrame source) {
        if (context == null || source.width() != sourceWidth || source.height() != sourceHeight
                || source.format() != sourceFormat) {
            open(source);
        }
        // An encoder may still be using the previous picture. Then this provides new memory.
        avutil.av_frame_make_writable(target);
        if (sws_scale_frame(context, target, source) < 0) {
            throw new IllegalStateException("A picture of the video cannot be converted");
        }
        return target;
    }

    /** Returns the converted picture without gaps between its rows. */
    byte[] toBytes(AVFrame source) {
        convert(source);
        byte[] pixels = new byte[(int) packed.capacity()];
        avutil.av_image_copy_to_buffer(packed, pixels.length, target.data(), target.linesize(),
                format, width, height, 1);
        packed.get(pixels);
        return pixels;
    }

    private void open(AVFrame source) {
        sws_freeContext(context);
        sourceWidth = source.width();
        sourceHeight = source.height();
        sourceFormat = source.format();
        context = sws_alloc_context();
        avutil.av_opt_set_int(context, "srcw", sourceWidth, 0);
        avutil.av_opt_set_int(context, "srch", sourceHeight, 0);
        avutil.av_opt_set_int(context, "src_format", sourceFormat, 0);
        avutil.av_opt_set_int(context, "dstw", width, 0);
        avutil.av_opt_set_int(context, "dsth", height, 0);
        avutil.av_opt_set_int(context, "dst_format", format, 0);
        avutil.av_opt_set_int(context, "sws_flags", scaling, 0);
        // Zero stands for one thread per core.
        avutil.av_opt_set_int(context, "threads", 0, 0);
        if (sws_init_context(context, null, null) < 0) {
            throw new IllegalStateException("The pixel format of the video is not supported");
        }
        boolean fullRange = source.color_range() == avutil.AVCOL_RANGE_JPEG
                || sourceFormat == avutil.AV_PIX_FMT_YUVJ420P || sourceFormat == avutil.AV_PIX_FMT_YUVJ422P
                || sourceFormat == avutil.AV_PIX_FMT_YUVJ444P;
        boolean toRgb = format == avutil.AV_PIX_FMT_BGRA;
        sws_setColorspaceDetails(context, sws_getCoefficients(colorSpace(source)), fullRange ? 1 : 0,
                sws_getCoefficients(SWS_CS_ITU709), toRgb ? 1 : 0, 0, FULL_STRENGTH, FULL_STRENGTH);
    }

    private static int colorSpace(AVFrame source) {
        int stated = source.colorspace();
        if (stated == avutil.AVCOL_SPC_UNSPECIFIED || stated == avutil.AVCOL_SPC_RGB) {
            return source.height() >= HD_HEIGHT ? SWS_CS_ITU709 : SWS_CS_ITU601;
        }
        return stated;
    }

    @Override
    public void close() {
        sws_freeContext(context);
        context = null;
        avutil.av_frame_free(target);
        packed.close();
    }
}
