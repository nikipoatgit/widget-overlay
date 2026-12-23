package com.nikipo.ardupilotoverlay.overlay.widget;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;

/** Draws a widget as a transparent image for a video surface of any size. Works on any thread. */
public final class WidgetRenderer {

    private static final double REFERENCE_SIZE = 1080;
    /** Room around the widget, enough for the usual shadow. */
    private static final double MARGIN = 14;
    /** From this alpha value on, a pixel hides the shadow below it. */
    private static final int COVERED = 100;

    private WidgetRenderer() {
    }

    /** Size of the rendered image in pixels of the video surface. */
    public static WidgetStyle.Size size(WidgetStyle style, StyleInput input,
                                        double surfaceWidth, double surfaceHeight) {
        WidgetStyle.Size size = style.size(input);
        double width = size.width() + 2 * margin(input);
        double height = size.height() + 2 * margin(input);
        double scale = scale(width, height, input, surfaceWidth, surfaceHeight);
        WidgetStyle.Size box = rotatedBox(width * scale, height * scale, input);
        // Without the small reduction, rounding errors of the rotation would add a pixel.
        return new WidgetStyle.Size(Math.max(1, Math.ceil(box.width() - 1e-6)),
                Math.max(1, Math.ceil(box.height() - 1e-6)));
    }

    /** Size of the visible part in the middle of the image, without the room around it. */
    public static WidgetStyle.Size visibleSize(WidgetStyle style, StyleInput input,
                                               double surfaceWidth, double surfaceHeight) {
        WidgetStyle.Size size = style.size(input);
        double scale = scale(size.width() + 2 * margin(input), size.height() + 2 * margin(input),
                input, surfaceWidth, surfaceHeight);
        return rotatedBox(size.width() * scale, size.height() * scale, input);
    }

    /** The upright box around a rotated rectangle. */
    private static WidgetStyle.Size rotatedBox(double width, double height, StyleInput input) {
        double angle = Math.toRadians(input.get(WidgetStyle.ROTATION));
        double cosine = Math.abs(Math.cos(angle));
        double sine = Math.abs(Math.sin(angle));
        return new WidgetStyle.Size(width * cosine + height * sine, width * sine + height * cosine);
    }

    public static BufferedImage render(WidgetStyle style, StyleInput input,
                                       double surfaceWidth, double surfaceHeight) {
        WidgetStyle.Size size = style.size(input);
        double width = size.width() + 2 * margin(input);
        double height = size.height() + 2 * margin(input);
        double scale = scale(width, height, input, surfaceWidth, surfaceHeight);
        WidgetStyle.Size pixels = size(style, input, surfaceWidth, surfaceHeight);

        BufferedImage content = new BufferedImage((int) pixels.width(), (int) pixels.height(),
                BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g = content.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        double rotation = input.get(WidgetStyle.ROTATION);
        if (rotation != 0) {
            g.translate(pixels.width() / 2, pixels.height() / 2);
            g.rotate(Math.toRadians(rotation));
            g.translate(-width * scale / 2, -height * scale / 2);
        }
        g.scale(scale, scale);
        if (style.applies(WidgetStyle.FLIPPED, input) && input.get(WidgetStyle.FLIPPED)) {
            // Styles turn text and directions back, see Drawing.unflipped.
            g.translate(width, 0);
            g.scale(-1, 1);
        }
        g.translate(margin(input), margin(input));
        style.paint(g, input);
        g.dispose();

        double shadow = input.get(WidgetStyle.SHADOW) / 100;
        if (shadow > 0) {
            addShadow(content, scale, shadow, input);
        }
        double opacity = input.get(WidgetStyle.OPACITY) / 100;
        if (opacity < 1) {
            // Applied to the finished picture, so overlapping parts do not show through.
            g = content.createGraphics();
            g.setComposite(AlphaComposite.DstIn.derive((float) opacity));
            g.fillRect(0, 0, content.getWidth(), content.getHeight());
            g.dispose();
        }
        return content;
    }

    private static double margin(StyleInput input) {
        return Math.max(MARGIN, 2 * input.get(WidgetStyle.SHADOW_BLUR) + input.get(WidgetStyle.SHADOW_DISTANCE) + 2);
    }

    /**
     * The shorter side counts, so widgets also fit on upright videos. They never exceed the video,
     * unless they are rotated: turning a widget must not change its size.
     */
    private static double scale(double width, double height, StyleInput input,
                                double surfaceWidth, double surfaceHeight) {
        double wanted = Math.min(surfaceWidth, surfaceHeight) / REFERENCE_SIZE * input.get(WidgetStyle.SIZE) / 100;
        return Math.min(wanted, Math.min(surfaceWidth / width, surfaceHeight / height));
    }

    /**
     * Adds a blurred copy in one colour below the picture. The blur works on a reduced
     * copy, which looks the same and is much faster.
     */
    private static void addShadow(BufferedImage image, double scale, double strength, StyleInput input) {
        int width = image.getWidth();
        int height = image.getHeight();
        int[] pixels = ((DataBufferInt) image.getRaster().getDataBuffer()).getData();
        int cell = Math.max(1, (int) Math.round(scale * 3));
        // One extra cell on the far sides, so every pixel has a neighbour to blend with.
        int columns = Math.ceilDiv(width, cell) + 1;
        int rows = Math.ceilDiv(height, cell) + 1;
        int[] alpha = new int[columns * rows];
        for (int y = 0; y < height; y++) {
            int cellIndex = y / cell * columns;
            int offset = y * width;
            for (int start = 0; start < width; start += cell) {
                int sum = 0;
                for (int x = start; x < Math.min(start + cell, width); x++) {
                    sum += pixels[offset + x] >>> 24;
                }
                alpha[cellIndex++] += sum;
            }
        }
        for (int i = 0; i < alpha.length; i++) {
            alpha[i] /= cell * cell;
        }
        int radius = Math.max(0, (int) Math.round(input.get(WidgetStyle.SHADOW_BLUR) * scale / cell));
        for (int pass = 0; pass < 2; pass++) {
            alpha = blurRowsAndTranspose(alpha, columns, rows, radius);
            alpha = blurRowsAndTranspose(alpha, rows, columns, radius);
        }

        // Blended with whole numbers, because this runs for every pixel. Weights go up to 256.
        int[] column = new int[width];
        int[] rightWeight = new int[width];
        for (int x = 0; x < width; x++) {
            double position = Math.max(0, (x + 0.5) / cell - 0.5);
            column[x] = (int) position;
            rightWeight[x] = (int) ((position - column[x]) * 256);
        }
        // Thin lines lose most of their strength when blurred, so it is raised again.
        int gain = (int) (strength * 1.8 * 256);
        Color color = input.color(WidgetStyle.SHADOW_COLOR);
        int red = color.getRed();
        int green = color.getGreen();
        int blue = color.getBlue();
        int most = (int) (strength * color.getAlpha());
        int drop = (int) Math.round(input.get(WidgetStyle.SHADOW_DISTANCE) * scale);
        for (int y = drop; y < height; y++) {
            double position = Math.max(0, (y - drop + 0.5) / cell - 0.5);
            int row = ((int) position) * columns;
            int down = (int) ((position - (int) position) * 256);
            for (int x = 0; x < width; x++) {
                int pixel = pixels[y * width + x];
                int own = pixel >>> 24;
                // No shadow below the picture itself, or it would show through see-through panels.
                if (own >= COVERED) {
                    continue;
                }
                int index = row + column[x];
                int left = alpha[index] * (256 - down) + alpha[index + columns] * down;
                int right = alpha[index + 1] * (256 - down) + alpha[index + columns + 1] * down;
                if ((left | right) == 0) {
                    continue;
                }
                int blurred = left * (256 - rightWeight[x]) + right * rightWeight[x] >>> 16;
                int shadow = Math.min(most, blurred * gain >>> 8) * (COVERED - own) / COVERED;
                int added = shadow * (255 - own) / 255;
                // Colours are stored multiplied by their opacity.
                pixels[y * width + x] = own + added << 24
                        | (pixel >> 16 & 0xFF) + red * added / 255 << 16
                        | (pixel >> 8 & 0xFF) + green * added / 255 << 8
                        | (pixel & 0xFF) + blue * added / 255;
            }
        }
    }

    private static int[] blurRowsAndTranspose(int[] source, int width, int height, int radius) {
        int[] result = new int[source.length];
        int window = 2 * radius + 1;
        for (int y = 0; y < height; y++) {
            int sum = 0;
            for (int x = -radius; x < width; x++) {
                sum += x + radius < width ? source[y * width + x + radius] : 0;
                sum -= x - radius - 1 >= 0 ? source[y * width + x - radius - 1] : 0;
                if (x >= 0) {
                    result[x * height + y] = sum / window;
                }
            }
        }
        return result;
    }
}
