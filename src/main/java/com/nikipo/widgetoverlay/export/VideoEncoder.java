package com.nikipo.widgetoverlay.export;

import com.nikipo.widgetoverlay.export.model.ExportSettings;
import com.nikipo.widgetoverlay.export.model.FileFormat;
import com.nikipo.widgetoverlay.export.model.OutputFormat;
import com.nikipo.widgetoverlay.export.model.Processor;
import com.nikipo.widgetoverlay.export.model.VideoCodec;
import com.nikipo.widgetoverlay.media.PixelConverter;
import org.bytedeco.ffmpeg.avcodec.AVCodec;
import org.bytedeco.ffmpeg.avcodec.AVCodecContext;
import org.bytedeco.ffmpeg.avcodec.AVPacket;
import org.bytedeco.ffmpeg.avformat.AVFormatContext;
import org.bytedeco.ffmpeg.avformat.AVIOContext;
import org.bytedeco.ffmpeg.avformat.AVStream;
import org.bytedeco.ffmpeg.avutil.AVDictionary;
import org.bytedeco.ffmpeg.avutil.AVFrame;
import org.bytedeco.ffmpeg.avutil.AVRational;
import org.bytedeco.javacpp.FloatPointer;
import org.bytedeco.javacpp.IntPointer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.FloatBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static org.bytedeco.ffmpeg.global.avcodec.*;
import static org.bytedeco.ffmpeg.global.avformat.*;
import static org.bytedeco.ffmpeg.global.avutil.*;
import static org.bytedeco.ffmpeg.global.swscale.SWS_BILINEAR;

/**
 * Writes pictures and sound to a video file. It uses FFmpeg directly, because the recorder of JavaCV stores
 * wrong durations in MKV and WebM files.
 */
final class VideoEncoder implements AutoCloseable {

    private static final Logger logger = LoggerFactory.getLogger(VideoEncoder.class);
    private static final double SECONDS_BETWEEN_KEYFRAMES = 2;
    /** Results of {@link #works}, by codec and processor. */
    private static final Map<String, Boolean> TESTED = new ConcurrentHashMap<>();

    private final AVFormatContext file;
    private Track video;
    /** Null for a video without sound. */
    private Track audio;
    /** Only for graphics that need a copy of the pictures in their own memory. */
    private VaapiDevice graphics;
    private PixelConverter converter;
    private AVFrame picture;
    /** Sound for the next block, both channels in turn. */
    private float[] block;
    private long pictures;
    private long samplesWritten;
    /** How many values of the block are set. */
    private int filled;

    /** Opens the file with the wanted processor. If that fails, the next best one is used. */
    static VideoEncoder open(Path file, ExportSettings settings, OutputFormat output, boolean sound)
            throws IOException {
        List<Processor> candidates = settings.getProcessor() == Processor.AUTO
                || !works(settings.getCodec(), settings.getProcessor())
                        ? available(settings.getCodec()) : List.of(settings.getProcessor(), Processor.CPU);
        IOException failure = null;
        for (Processor processor : candidates) {
            try {
                VideoEncoder encoder = new VideoEncoder(file, settings, output, processor, sound);
                logger.info("Exporting {} with {}", output, encoderName(settings.getCodec(), processor));
                return encoder;
            } catch (IOException e) {
                // Graphics cards have limits, for example for the size of the picture.
                logger.warn("{} cannot encode {}", processor, output, e);
                failure = e;
            }
        }
        throw new IOException("This combination of settings does not work. Try another codec or resolution.", failure);
    }

    /** The processors that can use the codec on this computer, the fastest first. Slow when called first. */
    static List<Processor> available(VideoCodec codec) {
        return Stream.of(Processor.NVIDIA, Processor.APPLE, Processor.AMD, Processor.INTEL, Processor.CPU)
                .filter(processor -> works(codec, processor)).toList();
    }

    /** Names the graphics that this computer has but cannot use, because their driver is missing. */
    static List<Processor> withoutDriver() {
        return Stream.of(Processor.AMD, Processor.INTEL)
                .filter(processor -> VaapiDevice.exists(processor) && !works(VideoCodec.H264, processor)).toList();
    }

    private static String encoderName(VideoCodec codec, Processor processor) {
        String name = codec.encoder(processor);
        return VaapiDevice.isUsedFor(processor) ? name.substring(0, name.indexOf('_')) + "_vaapi" : name;
    }

    /** FFmpeg lists encoders even when the graphics card or its driver is missing, so each is tried once. */
    private static boolean works(VideoCodec codec, Processor processor) {
        if (codec.encoder(processor) == null) {
            return false;
        }
        return processor == Processor.CPU || TESTED.computeIfAbsent(codec.name() + processor, test -> {
            ExportSettings settings = new ExportSettings();
            settings.setCodec(codec);
            Path file = null;
            try {
                file = Files.createTempFile("encoder-test", ".mp4");
                OutputFormat small = new OutputFormat(640, 360, 30, 2_000_000);
                try (VideoEncoder encoder = new VideoEncoder(file, settings, small, processor, false)) {
                    encoder.writePicture(new int[640 * 360]);
                    encoder.finish();
                }
                return true;
            } catch (IOException e) {
                logger.info("{} is not available with {}: {}", codec, processor, e.getMessage());
                return false;
            } finally {
                deleteQuietly(file);
            }
        });
    }

    private VideoEncoder(Path target, ExportSettings settings, OutputFormat output, Processor processor, boolean sound)
            throws IOException {
        FileFormat format = settings.getFormat();
        // Intel's encoders and VAAPI accept only this format.
        int pixelFormat =
                processor == Processor.INTEL || VaapiDevice.isUsedFor(processor) ? AV_PIX_FMT_NV12 : AV_PIX_FMT_YUV420P;
        file = new AVFormatContext(null);
        check(avformat_alloc_output_context2(file, null, format.muxer(), target.toString()), "create the file");
        try {
            graphics = VaapiDevice.isUsedFor(processor) ? new VaapiDevice(processor) : null;
            video = new Track(encoderName(settings.getCodec(), processor), codec -> {
                AVRational frameRate = av_d2q(output.frameRate(), 1_001_000);
                codec.width(output.width()).height(output.height()).pix_fmt(pixelFormat);
                codec.framerate(frameRate).time_base(av_inv_q(frameRate));
                codec.gop_size((int) Math.ceil(output.frameRate() * SECONDS_BETWEEN_KEYFRAMES));
                codec.bit_rate(output.videoBitrate());
                if (settings.getCodec() != VideoCodec.AV1) {
                    // Difficult scenes may use more than the average.
                    codec.rc_max_rate(output.videoBitrate() * 3 / 2);
                    codec.rc_buffer_size((int) Math.min(Integer.MAX_VALUE, output.videoBitrate() * 2));
                }
                // Tells players which colours the numbers stand for.
                codec.colorspace(AVCOL_SPC_BT709).color_primaries(AVCOL_PRI_BT709).color_trc(AVCOL_TRC_BT709);
                codec.color_range(AVCOL_RANGE_MPEG);
                if (graphics != null) {
                    graphics.connect(codec);
                }
            });
            if (settings.getCodec() == VideoCodec.H265 && (format == FileFormat.MP4 || format == FileFormat.MOV)) {
                // Apple's players only accept H.265 with this name.
                video.stream.codecpar().codec_tag(MKTAG((byte) 'h', (byte) 'v', (byte) 'c', (byte) '1'));
            }
            audio = !sound ? null : new Track(format.audioEncoder(), codec -> {
                codec.sample_rate(SoundTrack.SAMPLE_RATE).time_base(av_make_q(1, SoundTrack.SAMPLE_RATE));
                codec.sample_fmt(format.audioSampleFormat());
                av_channel_layout_default(codec.ch_layout(), SoundTrack.CHANNELS);
                codec.bit_rate(settings.getAudioKbps() * 1000L);
            });
            AVIOContext io = new AVIOContext(null);
            check(avio_open(io, target.toString(), AVIO_FLAG_WRITE), "write to this folder");
            file.pb(io);
            AVDictionary options = new AVDictionary(null);
            if (format == FileFormat.MP4 || format == FileFormat.MOV) {
                // Lets websites start playing before everything is loaded.
                av_dict_set(options, "movflags", "+faststart", 0);
            }
            int result = avformat_write_header(file, options);
            av_dict_free(options);
            check(result, "start the file");
            converter = new PixelConverter(output.width(), output.height(), pixelFormat, SWS_BILINEAR);
            picture = PixelConverter.createFrame(output.width(), output.height(), AV_PIX_FMT_BGRA);
            block = audio == null ? null : new float[audio.codec.frame_size() * SoundTrack.CHANNELS];
        } catch (IOException e) {
            close();
            throw e;
        }
    }

    /** A good balance of speed and quality. */
    private static Map<String, String> options(String encoder) {
        return switch (encoder) {
            case "libx264" -> Map.of("preset", "medium", "profile", "high");
            case "libx265" -> Map.of("preset", "fast");
            case "libsvtav1" -> Map.of("preset", "8");
            // Without "threads" it uses only one.
            case "libvpx-vp9" -> Map.of("deadline", "good", "cpu-used", "4", "row-mt", "1", "threads", "0");
            case "h264_nvenc" -> Map.of("preset", "p5", "rc", "vbr", "profile", "high");
            case "hevc_nvenc", "av1_nvenc" -> Map.of("preset", "p5", "rc", "vbr");
            default -> Map.of();
        };
    }

    /** @param pixels opaque RGB, row by row */
    void writePicture(int[] pixels) throws IOException {
        int width = picture.width();
        long rowInts = picture.linesize(0) / Integer.BYTES;
        IntPointer target = new IntPointer(picture.data(0));
        for (int row = 0; row < picture.height(); row++) {
            target.position(row * rowInts).put(pixels, row * width, width);
        }
        AVFrame converted = converter.convert(picture);
        converted.pts(pictures++);
        if (graphics == null) {
            video.write(converted);
            return;
        }
        AVFrame uploaded = graphics.upload(converted);
        try {
            video.write(uploaded);
        } finally {
            av_frame_free(uploaded);
        }
    }

    /** @param sound stereo, both channels in turn, at {@link SoundTrack#SAMPLE_RATE} */
    void writeSound(FloatBuffer sound) throws IOException {
        while (sound.hasRemaining()) {
            int count = Math.min(sound.remaining(), block.length - filled);
            sound.get(block, filled, count);
            filled += count;
            if (filled == block.length) {
                writeBlock();
            }
        }
    }

    /** Encoders take sound in blocks of a fixed size; only the last one may be shorter. */
    private void writeBlock() throws IOException {
        int count = filled / SoundTrack.CHANNELS;
        AVFrame frame = av_frame_alloc();
        try {
            frame.nb_samples(count);
            frame.format(audio.codec.sample_fmt());
            frame.sample_rate(audio.codec.sample_rate());
            av_channel_layout_copy(frame.ch_layout(), audio.codec.ch_layout());
            check(av_frame_get_buffer(frame, 0), "store the sound");
            if (av_sample_fmt_is_planar(frame.format()) == 0) {
                new FloatPointer(frame.data(0)).put(block, 0, filled);
            } else {
                for (int channel = 0; channel < SoundTrack.CHANNELS; channel++) {
                    float[] samples = new float[count];
                    for (int i = 0; i < count; i++) {
                        samples[i] = block[i * SoundTrack.CHANNELS + channel];
                    }
                    new FloatPointer(frame.data(channel)).put(samples);
                }
            }
            frame.pts(samplesWritten);
            audio.write(frame);
        } finally {
            av_frame_free(frame);
        }
        samplesWritten += count;
        filled = 0;
    }

    /** Completes the file. Without this it cannot be played. */
    void finish() throws IOException {
        if (audio != null) {
            if (filled > 0) {
                writeBlock();
            }
            audio.write(null);
        }
        video.write(null);
        check(av_write_trailer(file), "complete the file");
    }

    @Override
    public void close() {
        if (converter != null) {
            converter.close();
        }
        av_frame_free(picture);
        for (Track track : new Track[]{video, audio}) {
            if (track != null) {
                track.close();
            }
        }
        if (graphics != null) {
            graphics.close();
        }
        if (file.pb() != null) {
            avio_closep(file.pb());
        }
        avformat_free_context(file);
    }

    /** One encoder and its part of the file. */
    private final class Track {
        private final AVCodecContext codec;
        private final AVStream stream;
        private final AVPacket packet = av_packet_alloc();

        Track(String encoder, Consumer<AVCodecContext> setUp) throws IOException {
            AVCodec type = avcodec_find_encoder_by_name(encoder);
            if (type == null) {
                throw new IOException(encoder + " is missing");
            }
            codec = avcodec_alloc_context3(type);
            setUp.accept(codec);
            if ((file.oformat().flags() & AVFMT_GLOBALHEADER) != 0) {
                codec.flags(codec.flags() | AV_CODEC_FLAG_GLOBAL_HEADER);
            }
            AVDictionary options = new AVDictionary(null);
            options(encoder).forEach((name, value) -> av_dict_set(options, name, value, 0));
            int result = avcodec_open2(codec, type, options);
            av_dict_free(options);
            if (result < 0) {
                close();
            }
            check(result, "use " + encoder);
            stream = avformat_new_stream(file, null);
            stream.time_base(codec.time_base());
            stream.avg_frame_rate(codec.framerate());
            avcodec_parameters_from_context(stream.codecpar(), codec);
        }

        /** @param frame the next picture or sound, or null after the last one */
        void write(AVFrame frame) throws IOException {
            check(avcodec_send_frame(codec, frame), "encode");
            int result;
            while ((result = avcodec_receive_packet(codec, packet)) >= 0) {
                if (codec.codec_type() == AVMEDIA_TYPE_VIDEO && packet.duration() == 0) {
                    packet.duration(1);
                }
                av_packet_rescale_ts(packet, codec.time_base(), stream.time_base());
                packet.stream_index(stream.index());
                check(av_interleaved_write_frame(file, packet), "write to the disk");
            }
            if (result != AVERROR_EAGAIN() && result != AVERROR_EOF()) {
                check(result, "encode");
            }
        }

        void close() {
            av_packet_free(packet);
            avcodec_free_context(codec);
        }
    }

    private static void check(int result, String action) throws IOException {
        if (result < 0) {
            byte[] reason = new byte[AV_ERROR_MAX_STRING_SIZE];
            av_strerror(result, reason, reason.length);
            throw new IOException("Cannot " + action + ": " + new String(reason, StandardCharsets.UTF_8).trim());
        }
    }

    static void deleteQuietly(Path file) {
        try {
            if (file != null) {
                Files.deleteIfExists(file);
            }
        } catch (IOException e) {
            logger.warn("Cannot delete {}", file, e);
        }
    }
}
