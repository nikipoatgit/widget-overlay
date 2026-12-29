package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.widget.StyleInput;
import com.nikipo.widgetoverlay.overlay.widget.WidgetStyle.Size;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.NoninvertibleTransformException;
import java.awt.geom.Point2D;

/**
 * Lets a part follow the edge of the background, which only the style knows, and find its place in the content. It
 * travels with the graphics, so that the other parts need not pass it on.
 *
 * @param content where the content of the style begins
 */
record PanelEdge(JsonStyle style, StyleInput input, AffineTransform content) {

    /** Offsets are rounded to such a part of a pixel, which removes the errors of the steps before. */
    private static final double GRID = 1L << 40;

    private static final RenderingHints.Key KEY = new RenderingHints.Key(1) {
        @Override
        public boolean isCompatibleValue(Object value) {
            return value instanceof PanelEdge;
        }
    };

    static void set(Graphics2D g, JsonStyle style, StyleInput input) {
        g.setRenderingHint(KEY, new PanelEdge(style, input, g.getTransform()));
    }

    /** Draws a part whose top left corner is at a point. */
    interface Painter {
        void paint(Graphics2D g, double x, double y);
    }

    /**
     * Draws a part at its place in the whole content instead of at 0,0, so that no position is made of many rounded
     * steps. Such small errors would otherwise decide about edges that lie exactly between two pixels.
     */
    static void paintInContent(Graphics2D g, Painter part) {
        Point2D offset = offset(g);
        Graphics2D own = (Graphics2D) g.create();
        if (offset == null) {
            part.paint(own, 0, 0);
        } else {
            own.setTransform(((PanelEdge) g.getRenderingHint(KEY)).content);
            part.paint(own, offset.getX(), offset.getY());
        }
        own.dispose();
    }

    /** Where the origin of these graphics lies in the content, or null if they are also turned, mirrored or scaled. */
    private static Point2D offset(Graphics2D g) {
        AffineTransform own = g.getTransform();
        AffineTransform content = ((PanelEdge) g.getRenderingHint(KEY)).content;
        if (own.getScaleX() != content.getScaleX() || own.getScaleY() != content.getScaleY()
                || own.getShearX() != content.getShearX() || own.getShearY() != content.getShearY()) {
            return null;
        }
        try {
            Point2D rough = content.inverseTransform(own.transform(new Point2D.Double(), null), null);
            return new Point2D.Double(Math.rint(rough.getX() * GRID) / GRID, Math.rint(rough.getY() * GRID) / GRID);
        } catch (NoninvertibleTransformException e) {
            return null;
        }
    }

    /** The whole widget with its background. */
    static Size size(Graphics2D g) {
        PanelEdge edge = (PanelEdge) g.getRenderingHint(KEY);
        return edge.style.size(edge.input);
    }

    /** Fills the part of the shape that is inside the background. The shape is measured from the corner of the widget. */
    static void fillFromCorner(Graphics2D g, Shape shape) {
        PanelEdge edge = (PanelEdge) g.getRenderingHint(KEY);
        Size whole = edge.style.size(edge.input);
        Size inner = edge.style.contentSize(edge.input);
        Graphics2D own = (Graphics2D) g.create();
        own.setTransform(edge.content);
        AffineTransform corner = AffineTransform.getTranslateInstance((inner.width() - whole.width()) / 2,
                (inner.height() - whole.height()) / 2);
        Area area = edge.style.insidePanel(edge.input, corner.createTransformedShape(shape));
        own.translate(corner.getTranslateX(), corner.getTranslateY());
        area.transform(AffineTransform.getTranslateInstance(-corner.getTranslateX(), -corner.getTranslateY()));
        own.fill(area);
        own.dispose();
    }

    /** Fills the part of the shape that is inside the background. */
    static void fill(Graphics2D g, Shape shape) {
        PanelEdge edge = (PanelEdge) g.getRenderingHint(KEY);
        try {
            AffineTransform toContent = edge.content.createInverse();
            toContent.concatenate(g.getTransform());
            toContent = withoutNoise(toContent);
            Graphics2D own = (Graphics2D) g.create();
            own.setTransform(edge.content);
            own.fill(edge.style.insidePanel(edge.input, toContent.createTransformedShape(shape)));
            own.dispose();
        } catch (NoninvertibleTransformException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Edges that lie exactly on the edge of the background must stay there after the calculation. */
    private static AffineTransform withoutNoise(AffineTransform transform) {
        double[] numbers = new double[6];
        transform.getMatrix(numbers);
        for (int i = 0; i < numbers.length; i++) {
            double whole = Math.rint(numbers[i]);
            numbers[i] = Math.abs(numbers[i] - whole) < 1e-9 ? whole : numbers[i];
        }
        return new AffineTransform(numbers);
    }
}
