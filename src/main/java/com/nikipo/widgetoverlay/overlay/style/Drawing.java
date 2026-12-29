package com.nikipo.widgetoverlay.overlay.style;

import com.nikipo.widgetoverlay.overlay.widget.Section;
import com.nikipo.widgetoverlay.overlay.widget.StyleProperty.ColorProperty;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.Paint;
import java.awt.Rectangle;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.function.Consumer;

/** Colours and drawing helpers that give all styles the same look. */
public final class Drawing {

    public static final ColorProperty TEXT = new ColorProperty("textColor", "Text", "#ffffffff", Section.COLORS);
    public static final ColorProperty ACCENT = new ColorProperty("accent", "Accent", "#38bdf8ff", Section.COLORS);
    static final ColorProperty LABEL_COLOR = new ColorProperty("labelColor", "Label text", "#ffffffb8", Section.COLORS);
    public static final ColorProperty TRACK = new ColorProperty("track", "Unfilled part", "#ffffff40", Section.COLORS);

    static final String PANEL = "#0f172a99";
    public static final String GOOD = "#34d399ff";
    public static final String WARNING = "#fbbf24ff";
    public static final String BAD = "#f87171ff";

    /** The same setting as {@link #TEXT}, for styles whose text is not white. */
    public static ColorProperty text(String color) {
        return new ColorProperty(TEXT.key(), TEXT.label(), color, TEXT.section());
    }

    public static ColorProperty accent(String color) {
        return new ColorProperty(ACCENT.key(), ACCENT.label(), color, ACCENT.section());
    }

    public static ColorProperty labelColor(String color) {
        return new ColorProperty(LABEL_COLOR.key(), LABEL_COLOR.label(), color, LABEL_COLOR.section());
    }

    public static ColorProperty track(String color) {
        return new ColorProperty(TRACK.key(), TRACK.label(), color, TRACK.section());
    }

    private Drawing() {
    }

    /**
     * Where text and directions are drawn. In a flipped widget, this part of it is turned back, so it moves
     * to the other side but stays readable. Parts that belong together, such as a number and its unit, need
     * a common one.
     *
     * @return a copy of the graphics, to be disposed
     */
    public static Graphics2D unflipped(Graphics2D g, double left, double width) {
        Graphics2D part = (Graphics2D) g.create();
        if (part.getTransform().getDeterminant() < 0) {
            part.translate(2 * left + width, 0);
            part.scale(-1, 1);
        }
        return part;
    }

    public static void line(Graphics2D g, Shape shape, Color color, double width) {
        g.setColor(color);
        g.setStroke(new BasicStroke((float) width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(shape);
    }

    /**
     * An arc around the origin.
     *
     * @param from  angle of its start; 0 is up and 90 is right, like on a compass
     * @param sweep length in degrees; negative values run against the clock
     * @param cap   {@link BasicStroke#CAP_ROUND} or {@link BasicStroke#CAP_BUTT}
     */
    public static void arc(Graphics2D g, double radius, double from, double sweep, double width, int cap, Color color) {
        g.setColor(color);
        g.setStroke(new BasicStroke((float) width, cap, BasicStroke.JOIN_ROUND));
        g.draw(new Arc2D.Double(-radius, -radius, 2 * radius, 2 * radius, 90 - from, -sweep, Arc2D.OPEN));
    }

    /** A line that points away from the origin, at an angle like on a compass. */
    public static void tick(Graphics2D g, double angle, double from, double to, double width, Color color) {
        double x = Math.sin(Math.toRadians(angle));
        double y = -Math.cos(Math.toRadians(angle));
        g.setColor(color);
        g.setStroke(new BasicStroke((float) width, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(x * from, y * from, x * to, y * to));
    }

    /** The same colour with another opacity, from 0 to 1, on top of its own. */
    public static Color faded(Color color, double opacity) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), (int) (color.getAlpha() * opacity));
    }

    /** The colour for a level line whose ends disappear on this part of its length, less than 0.5. */
    public static Paint fadingEnds(Color color, double from, double to, double part) {
        if (part <= 0 || to <= from) {
            return color;
        }
        Color clear = faded(color, 0);
        return new LinearGradientPaint((float) from, 0, (float) to, 0,
                new float[]{0, (float) part, (float) (1 - part), 1}, new Color[]{clear, color, color, clear});
    }

    /** A triangle whose tip is at a point. At 0 degrees it points up, at 90 to the right. */
    public static void pointer(Graphics2D g, double x, double y, double size, double degrees, Color color) {
        Path2D triangle = new Path2D.Double();
        triangle.moveTo(0, 0);
        triangle.lineTo(-size * 0.6, size);
        triangle.lineTo(size * 0.6, size);
        triangle.closePath();
        AffineTransform position = AffineTransform.getTranslateInstance(x, y);
        position.rotate(Math.toRadians(degrees));
        g.setColor(color);
        g.fill(position.createTransformedShape(triangle));
    }

    /**
     * A colour between two others; fraction 0 gives the first and 1 the second. The hue of a see-through
     * colour counts less, so an invisible one only makes the other fade.
     */
    public static Color mix(Color first, Color second, double fraction) {
        double part = Math.max(0, Math.min(1, fraction));
        double alpha = first.getAlpha() * (1 - part) + second.getAlpha() * part;
        double weight = alpha == 0 ? 0 : second.getAlpha() * part / alpha;
        return new Color((int) (first.getRed() + weight * (second.getRed() - first.getRed())),
                (int) (first.getGreen() + weight * (second.getGreen() - first.getGreen())),
                (int) (first.getBlue() + weight * (second.getBlue() - first.getBlue())), (int) alpha);
    }

    /** Draws a line made of several parts, so that see-through colours do not add up where the parts overlap. */
    public static void joined(Graphics2D g, Rectangle2D area, Consumer<Graphics2D> parts) {
        Rectangle pixels = g.getTransform().createTransformedShape(area).getBounds();
        BufferedImage layer = new BufferedImage(pixels.width + 1, pixels.height + 1,
                BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D line = layer.createGraphics();
        line.setRenderingHints(g.getRenderingHints());
        line.translate(-pixels.x, -pixels.y);
        line.transform(g.getTransform());
        line.setComposite(AlphaComposite.Src);
        parts.accept(line);
        line.dispose();
        Graphics2D target = (Graphics2D) g.create();
        target.setTransform(new AffineTransform());
        target.drawImage(layer, pixels.x, pixels.y, null);
        target.dispose();
    }

    /** Position of a value between two limits, from 0 to 1. */
    public static double fraction(double value, double min, double max) {
        return Double.isFinite(value) && max != min ? Math.max(0, Math.min(1, (value - min) / (max - min))) : 0;
    }
}
