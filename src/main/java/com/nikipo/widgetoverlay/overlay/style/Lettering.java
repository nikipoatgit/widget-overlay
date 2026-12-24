package com.nikipo.widgetoverlay.overlay.style;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.Graphics2D;
import java.awt.font.FontRenderContext;
import java.awt.font.GlyphVector;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A font at one size. All digits take the same width, so changing numbers do not jitter.
 *
 * @param tracking extra space between letters, as a fraction of the size
 */
public record Lettering(Font font, double tracking) {

    private static final Map<String, String> FILES = new LinkedHashMap<>();

    static {
        FILES.put("Modern", "Barlow-SemiBold");
        FILES.put("Condensed", "BarlowCondensed-SemiBold");
        FILES.put("Condensed italic", "BarlowCondensed-SemiBoldItalic");
        FILES.put("Inter", "Inter-SemiBold");
        FILES.put("Outfit", "Outfit-SemiBold");
        FILES.put("Titillium", "TitilliumWeb-SemiBold");
        FILES.put("Saira", "SairaCondensed-SemiBold");
        FILES.put("B612", "B612-Bold");
        FILES.put("Tech mono", "ShareTechMono-Regular");
        FILES.put("Bold", "NotoSans-Bold");
        FILES.put("Regular", "NotoSans-Regular");
        FILES.put("Mono", "NotoSansMono-Regular");
    }

    /** The fonts the user can choose from. */
    public static final List<String> NAMES = List.copyOf(FILES.keySet());

    private static final FontRenderContext CONTEXT = new FontRenderContext(null, true, true);
    private static final Map<String, Font> LOADED = new ConcurrentHashMap<>();
    private static final double LABEL_TRACKING = 0.06;

    public static Lettering of(String name, double size) {
        return new Lettering(font(FILES.get(name), size), 0);
    }

    static Lettering modern(double size) {
        return of("Modern", size);
    }

    /** For small captions in capitals. */
    public static Lettering label(double size) {
        return new Lettering(font("Barlow-Medium", size), LABEL_TRACKING);
    }

    /** The same font with letters further apart, which suits small capitals. */
    public Lettering spaced(double newTracking) {
        return new Lettering(font, newTracking);
    }

    public Lettering resized(double factor) {
        return new Lettering(font.deriveFont((float) (font.getSize2D() * factor)), tracking);
    }

    /** The same font, smaller if the text would not fit. */
    public Lettering fitting(String text, double room) {
        double width = width(text);
        return width <= room ? this : resized(Math.max(0.01, room / width));
    }

    /** Height of capital letters and digits. */
    public double capitalHeight() {
        return font.createGlyphVector(CONTEXT, "H").getVisualBounds().getHeight();
    }

    public double width(String text) {
        return layOut(text, null, 0, 0);
    }

    public void draw(Graphics2D g, String text, double x, double baseline, Color color) {
        Path2D shape = new Path2D.Double();
        double width = layOut(text, shape, x, baseline);
        Graphics2D part = Drawing.unflipped(g, x, width);
        part.setColor(color);
        part.fill(shape);
        part.dispose();
    }

    /** Draws a value and the unit behind it, which stay in this order when the widget is flipped. */
    public void drawWithUnit(Graphics2D g, String text, double x, double baseline, Color color,
                             Lettering unitFont, String unit, double gap, Color unitColor) {
        double unitX = x + width(text) + gap;
        Graphics2D part = Drawing.unflipped(g, x, unit.isEmpty() ? width(text) : unitX + unitFont.width(unit) - x);
        draw(part, text, x, baseline, color);
        unitFont.draw(part, unit, unitX, baseline, unitColor);
        part.dispose();
    }

    /** Draws the text with its middle at a point. */
    public void drawCentered(Graphics2D g, String text, double x, double y, Color color) {
        draw(g, text, x - width(text) / 2, y + capitalHeight() / 2, color);
    }

    /** Adds the text to a shape, if there is one, and returns the width. */
    private double layOut(String text, Path2D shape, double startX, double baseline) {
        if (text.isEmpty()) {
            return 0;
        }
        // Most of the fonts have only Latin letters, but labels and units may be typed in any language.
        Font used = font.canDisplayUpTo(text) < 0 ? font : font(FILES.get("Bold"), font.getSize2D());
        double digitWidth = digitWidth(used);
        double spacing = tracking * font.getSize2D();
        GlyphVector glyphs = used.createGlyphVector(CONTEXT, text);
        double x = 0;
        for (int i = 0; i < glyphs.getNumGlyphs(); i++) {
            double natural = glyphs.getGlyphMetrics(i).getAdvanceX();
            double advance = Character.isDigit(text.charAt(glyphs.getGlyphCharIndex(i))) ? digitWidth : natural;
            if (shape != null) {
                // Glyph outlines already include their natural position.
                double shift = startX + x + (advance - natural) / 2 - glyphs.getGlyphPosition(i).getX();
                shape.append(AffineTransform.getTranslateInstance(shift, baseline)
                        .createTransformedShape(glyphs.getGlyphOutline(i)), false);
            }
            x += advance + spacing;
        }
        return x - spacing;
    }

    private static double digitWidth(Font font) {
        GlyphVector digits = font.createGlyphVector(CONTEXT, "0123456789");
        double widest = 0;
        for (int i = 0; i < digits.getNumGlyphs(); i++) {
            widest = Math.max(widest, digits.getGlyphMetrics(i).getAdvanceX());
        }
        return widest;
    }

    private static Font font(String file, double size) {
        return LOADED.computeIfAbsent(file, Lettering::load).deriveFont((float) size);
    }

    private static Font load(String name) {
        try (InputStream file = Lettering.class.getResourceAsStream("/fonts/" + name + ".ttf")) {
            return Font.createFont(Font.TRUETYPE_FONT, file);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (FontFormatException e) {
            throw new IllegalStateException("Cannot read font " + name, e);
        }
    }
}
