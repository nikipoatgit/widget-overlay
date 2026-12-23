package com.nikipo.ardupilotoverlay.videoplayer;

import java.util.stream.IntStream;

/**
 * The colour settings of a video in the units of the JavaFX effect ColorAdjust, all from -1 to 1.
 * The editor uses that effect; {@link #apply} does the same for exported pictures.
 */
public record ColorAdjustment(double brightness, double contrast, double saturation, double hue) {

    private static final int BLOCK = 1 << 14;

    public static ColorAdjustment of(VideoInfo info) {
        return new ColorAdjustment(clamp(info.getBrightness() / 100.0),
                clamp((info.getContrast() - 100.0) / 200.0),
                clamp((info.getSaturation() - 100.0) / 100.0),
                clamp((info.getTemperature() + info.getTint()) / 400.0));
    }

    /** Changes opaque RGB pixels, using all processor cores. */
    public void apply(int[] pixels) {
        if (brightness == 0 && contrast == 0 && saturation == 0 && hue == 0) {
            return;
        }
        IntStream.range(0, Math.ceilDiv(pixels.length, BLOCK)).parallel().forEach(block -> {
            for (int i = block * BLOCK; i < Math.min(pixels.length, (block + 1) * BLOCK); i++) {
                pixels[i] = apply(pixels[i]);
            }
        });
    }

    private int apply(int pixel) {
        float gain = (float) (contrast > 0 ? 1 + 3 * contrast : 1 + contrast);
        float red = ((pixel >> 16 & 0xFF) / 255f - 0.5f) * gain + 0.5f;
        float green = ((pixel >> 8 & 0xFF) / 255f - 0.5f) * gain + 0.5f;
        float blue = ((pixel & 0xFF) / 255f - 0.5f) * gain + 0.5f;

        float most = Math.max(red, Math.max(green, blue));
        float range = most - Math.min(red, Math.min(green, blue));
        float h = 0;
        float s = 0;
        if (most > 0 && range > 0) {
            s = range / most;
            h = (most == red ? (green - blue) / range
                    : most == green ? 2 + (blue - red) / range : 4 + (red - green) / range) / 6;
        }
        h += (float) hue / 2;
        h -= (float) Math.floor(h);
        s = saturation > 0 ? s + (1 - s) * (float) saturation : s * (float) (1 + saturation);
        float v = most;
        if (brightness > 0) {
            s *= (float) (1 - brightness);
            v += (1 - v) * (float) brightness;
        } else {
            v *= (float) (1 + brightness);
        }
        s = Math.max(0, Math.min(1, s));
        v = Math.max(0, Math.min(1, v));
        return 0xFF000000 | channel(h, s, v, 5) << 16 | channel(h, s, v, 3) << 8 | channel(h, s, v, 1);
    }

    /** One channel of a colour given as hue, saturation and value; the offset is 5 for red, 3 for green, 1 for blue. */
    private static int channel(float h, float s, float v, int offset) {
        float k = (offset + h * 6) % 6;
        return Math.round(255 * (v - v * s * Math.max(0, Math.min(1, Math.min(k, 4 - k)))));
    }

    private static double clamp(double value) {
        return Math.max(-1, Math.min(1, value));
    }
}
