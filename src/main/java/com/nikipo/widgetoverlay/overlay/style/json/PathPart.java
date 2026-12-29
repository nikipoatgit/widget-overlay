package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.style.Drawing;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.util.List;
import java.util.Scanner;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;

/**
 * A filled shape of any form, for symbols such as an aircraft. "paths" are outlines in the way of SVG, with the
 * commands M x y, L x y, C x y x y x y and Z only, all separated by spaces. Several are joined into one shape, so
 * that see-through colours do not add up. With "line", only the outlines are drawn, that thick. "scale" makes the shape larger or smaller around the place of the part.
 */
final class PathPart implements Part {

    private static final int MOST_PATHS = 20;
    private static final int LONGEST = 4000;
    private static final double FARTHEST = 10_000;

    private final Shape shape;
    private final ToDoubleFunction<StyleInput> scale;
    private final ToDoubleFunction<StyleInput> line;
    private final Function<StyleInput, Color> color;

    PathPart(Fields fields) {
        List<String> paths = fields.texts("paths");
        if (paths.isEmpty() || paths.size() > MOST_PATHS) {
            throw fields.error("paths", "must be a list of 1 to " + MOST_PATHS + " outlines");
        }
        shape = paths.size() == 1 ? outline(fields, paths.getFirst()) : joined(fields, paths);
        scale = fields.numberOr("scale", 1);
        line = fields.has("line") ? fields.numberFrom(0, "line") : null;
        color = fields.color("color");
    }

    private static Area joined(Fields fields, List<String> paths) {
        Area all = new Area();
        paths.forEach(path -> all.add(new Area(outline(fields, path))));
        return all;
    }

    private static Path2D outline(Fields fields, String text) {
        if (!text.startsWith("M ") || text.length() > LONGEST) {
            throw fields.error("paths", "must begin with M and have at most " + LONGEST + " characters");
        }
        Path2D path = new Path2D.Double();
        Scanner words = new Scanner(text);
        while (words.hasNext()) {
            String command = words.next();
            switch (command) {
                case "M" -> path.moveTo(number(fields, words), number(fields, words));
                case "L" -> path.lineTo(number(fields, words), number(fields, words));
                case "C" -> path.curveTo(number(fields, words), number(fields, words), number(fields, words),
                        number(fields, words), number(fields, words), number(fields, words));
                case "Z" -> path.closePath();
                default -> throw fields.error("paths", "there is no command \"" + command + "\"");
            }
        }
        return path;
    }

    private static double number(Fields fields, Scanner words) {
        String word = words.hasNext() ? words.next() : "";
        if (!word.matches("-?\\d{1,5}(\\.\\d{1,9})?") || Math.abs(Double.parseDouble(word)) > FARTHEST) {
            throw fields.error("paths", "needs a number up to " + (int) FARTHEST + " instead of \"" + word + "\"");
        }
        return Double.parseDouble(word);
    }

    @Override
    public void paint(Graphics2D g, StyleInput input) {
        double size = scale.applyAsDouble(input);
        Shape scaled = AffineTransform.getScaleInstance(size, size).createTransformedShape(shape);
        if (line != null) {
            Drawing.line(g, scaled, color.apply(input), line.applyAsDouble(input));
        } else {
            g.setColor(color.apply(input));
            g.fill(scaled);
        }
    }
}
