package com.nikipo.ardupilotoverlay.export;

import java.util.Map;

/** How the video is compressed. */
public enum VideoCodec {
    H264("H.264 (plays everywhere)", 1, Map.of(Processor.CPU, "libx264", Processor.NVIDIA, "h264_nvenc",
            Processor.AMD, "h264_amf", Processor.INTEL, "h264_qsv", Processor.APPLE, "h264_videotoolbox")),
    H265("H.265 / HEVC (smaller files)", 0.6, Map.of(Processor.CPU, "libx265", Processor.NVIDIA, "hevc_nvenc",
            Processor.AMD, "hevc_amf", Processor.INTEL, "hevc_qsv", Processor.APPLE, "hevc_videotoolbox")),
    AV1("AV1 (smallest files)", 0.5, Map.of(Processor.CPU, "libsvtav1", Processor.NVIDIA, "av1_nvenc",
            Processor.AMD, "av1_amf", Processor.INTEL, "av1_qsv")),
    VP9("VP9 (for websites)", 0.6, Map.of(Processor.CPU, "libvpx-vp9", Processor.INTEL, "vp9_qsv"));

    private final String label;
    private final double bitrateFactor;
    private final Map<Processor, String> encoders;

    VideoCodec(String label, double bitrateFactor, Map<Processor, String> encoders) {
        this.label = label;
        this.bitrateFactor = bitrateFactor;
        this.encoders = encoders;
    }

    /** The bitrate it needs for the same quality, compared with H.264. */
    double bitrateFactor() {
        return bitrateFactor;
    }

    /** FFmpeg's name of the encoder, or null if there is none for the processor. */
    String encoder(Processor processor) {
        String encoder = encoders.get(processor);
        return encoder != null && VaapiDevice.isUsedFor(processor)
                ? encoder.substring(0, encoder.indexOf('_')) + "_vaapi" : encoder;
    }

    @Override
    public String toString() {
        return label;
    }
}
