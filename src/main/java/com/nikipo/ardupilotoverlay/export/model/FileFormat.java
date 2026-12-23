package com.nikipo.ardupilotoverlay.export.model;

import org.bytedeco.ffmpeg.global.avutil;

import java.util.List;

/** The kinds of video files. The first codec is the usual one. */
public enum FileFormat {
    MP4("MP4", "mp4", "mp4", List.of(VideoCodec.H264, VideoCodec.H265, VideoCodec.AV1)),
    MKV("MKV", "mkv", "matroska", List.of(VideoCodec.H264, VideoCodec.H265, VideoCodec.AV1, VideoCodec.VP9)),
    MOV("MOV", "mov", "mov", List.of(VideoCodec.H264, VideoCodec.H265)),
    WEBM("WebM", "webm", "webm", List.of(VideoCodec.VP9, VideoCodec.AV1));

    private final String label;
    private final String extension;
    private final String muxer;
    private final List<VideoCodec> codecs;

    FileFormat(String label, String extension, String muxer, List<VideoCodec> codecs) {
        this.label = label;
        this.extension = extension;
        this.muxer = muxer;
        this.codecs = codecs;
    }

    public String extension() {
        return extension;
    }

    public List<VideoCodec> codecs() {
        return codecs;
    }

    /** FFmpeg's name of the format. */
    public String muxer() {
        return muxer;
    }

    /** WebM does not allow AAC, which all others use. */
    public String audioEncoder() {
        return this == WEBM ? "libopus" : "aac";
    }

    /** What the audio encoder accepts. */
    public int audioSampleFormat() {
        return this == WEBM ? avutil.AV_SAMPLE_FMT_FLT : avutil.AV_SAMPLE_FMT_FLTP;
    }

    public String audioName() {
        return this == WEBM ? "Opus" : "AAC";
    }

    @Override
    public String toString() {
        return label;
    }
}
