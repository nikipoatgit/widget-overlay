package com.nikipo.widgetoverlay.export.model;

import com.nikipo.widgetoverlay.media.RotatedBox;

/** What the user chose on the export page. Saved with the project. */
public final class ExportSettings {

    /** Size of the exported picture. The number is its shorter side. */
    public enum Resolution {
        SOURCE("Same as video", 0),
        HD("HD 720p", 720),
        FULL_HD("Full HD 1080p", 1080),
        QHD("QHD 1440p", 1440),
        UHD("4K 2160p", 2160);

        private final String label;
        private final int shortSide;

        Resolution(String label, int shortSide) {
            this.label = label;
            this.shortSide = shortSide;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    public enum Quality {
        SMALL("Smaller file", 0.5),
        RECOMMENDED("Recommended", 1),
        HIGH("High", 2),
        CUSTOM("Custom", 0);

        private final String label;
        private final double factor;

        Quality(String label, double factor) {
            this.label = label;
            this.factor = factor;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private static final double UHD_PIXELS = 3840 * 2160;
    /** The AV1 encoder for the processor accepts no more. */
    private static final double MAX_AV1_BITRATE = 100_000_000;

    private Resolution resolution = Resolution.SOURCE;
    private double frameRate;
    private Quality quality = Quality.RECOMMENDED;
    private double customMbps = 8;
    private FileFormat format = FileFormat.MP4;
    private VideoCodec codec = VideoCodec.H264;
    private Processor processor = Processor.AUTO;
    private int audioKbps = 320;

    public Resolution getResolution() { return resolution; }
    public void setResolution(Resolution value) { resolution = value; }

    /** Frames per second, or 0 for the same as the video. */
    public double getFrameRate() { return frameRate; }
    public void setFrameRate(double value) { frameRate = value; }

    public Quality getQuality() { return quality; }
    public void setQuality(Quality value) { quality = value; }

    /** Video bitrate for {@link Quality#CUSTOM}. */
    public double getCustomMbps() { return customMbps; }
    public void setCustomMbps(double value) { customMbps = value; }

    public FileFormat getFormat() { return format; }
    public void setFormat(FileFormat value) { format = value; }
    public VideoCodec getCodec() { return codec; }
    public void setCodec(VideoCodec value) { codec = value; }
    public Processor getProcessor() { return processor; }
    public void setProcessor(Processor value) { processor = value; }
    public int getAudioKbps() { return audioKbps; }
    public void setAudioKbps(int value) { audioKbps = value; }

    /**
     * @param box             the picture including its rotation
     * @param sourceHeight    height of the video in pixels before its rotation
     * @param sourceFrameRate frames per second of the video
     */
    public OutputFormat output(RotatedBox box, int sourceHeight, double sourceFrameRate) {
        double scale = resolution == Resolution.SOURCE ? sourceHeight
                : resolution.shortSide / Math.min(box.width(), box.height());
        int width = even(box.width() * scale);
        int height = even(box.height() * scale);
        double rate = frameRate > 0 ? frameRate : sourceFrameRate;
        double bitrate = quality == Quality.CUSTOM ? customMbps * 1_000_000
                : usualBitrate(width, height, rate) * quality.factor * codec.bitrateFactor();
        if (codec == VideoCodec.AV1) {
            bitrate = Math.min(bitrate, MAX_AV1_BITRATE);
        }
        return new OutputFormat(width, height, rate, Math.round(bitrate));
    }

    /**
     * What YouTube recommends for uploads in H.264. Unusual sizes count as the nearest usual one. It has no
     * advice for more than 60 frames per second.
     */
    private static double usualBitrate(int width, int height, double frameRate) {
        int side = Math.min(width, height);
        double mbps = side < 600 ? 2.5 : side < 900 ? 5 : side < 1260 ? 8 : side < 1800 ? 16
                : 40 * Math.max(1, width * (double) height / UHD_PIXELS);
        return mbps * (frameRate > 60 ? 2 : frameRate > 30 ? 1.5 : 1) * 1_000_000;
    }

    /** Most codecs cannot store odd sizes. */
    private static int even(double size) {
        return Math.max(2, (int) Math.round(size / 2) * 2);
    }
}
