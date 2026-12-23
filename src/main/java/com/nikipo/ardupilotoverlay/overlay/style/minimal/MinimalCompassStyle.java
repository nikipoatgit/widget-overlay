package com.nikipo.ardupilotoverlay.overlay.style.minimal;

import com.nikipo.ardupilotoverlay.overlay.style.BaseStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Compass;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.NumberReading;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ChoiceProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/** Compass letters threaded on a hairline that slides past a small fixed mark, above the exact angle. */
final class MinimalCompassStyle extends BaseStyle {

    private static final String ID = "minimalCompass";
    private static final NumberProperty WIDTH = new NumberProperty(key(ID, "width"), "Width", 640.0, 200, 1800, 20,
            Section.LAYOUT);
    private static final NumberProperty RANGE = new NumberProperty(key(ID, "range"), "Visible angle (°)", 180.0,
            45, 360, 15, Section.SCALE);
    private static final ChoiceProperty STEP = new ChoiceProperty(key(ID, "step"), "Letter or number every", "45°",
            List.of("90°", "45°", "30°"), Section.SCALE);
    private static final NumberProperty LETTER_SIZE = new NumberProperty(key(ID, "letterSize"), "Letter size", 26.0,
            12, 80, 1, Section.TEXT);
    private static final ColorProperty LETTERS = new ColorProperty(key(ID, "letterColor"), "Letters", "#ffffffff",
            Section.COLORS);
    private static final ColorProperty LINE = new ColorProperty(key(ID, "lineColor"), "Line", "#ffffffb8",
            Section.COLORS);
    private static final NumberProperty LINE_WIDTH = new NumberProperty(key(ID, "lineWidth"), "Line thickness", 2.0,
            1, 12, 1, Section.DETAILS);
    private static final NumberProperty MARK_SIZE = new NumberProperty(key(ID, "markSize"), "Mark size", 15.0,
            4, 60, 1, Section.DETAILS);
    private static final FlagProperty NUMBER = new FlagProperty(key(ID, "number"), "Show angle", true,
            Section.CONTENT);

    private static final double GAP = 13;
    private static final double LETTER_GAP = 14;

    private final NumberReading reading;
    private final MinimalText text;

    MinimalCompassStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Compass line", PanelLook.none());
        this.reading = subject.number();
        this.text = new MinimalText(ID, subject, 50, false, false);
    }

    @Override
    protected boolean canFlip() {
        return false;
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(text.properties());
        all.addAll(List.of(NUMBER, WIDTH, MinimalDrawing.ACCENT, LETTERS, LINE, LETTER_SIZE, RANGE, STEP, LINE_WIDTH,
                MARK_SIZE));
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        boolean ofNumber = text.properties().contains(property)
                && !reading.adjustment().properties().contains(property);
        return !ofNumber || input.get(NUMBER) && text.applies(property, input);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        double height = stripHeight(input);
        if (!input.get(NUMBER)) {
            return new Size(input.get(WIDTH), height);
        }
        MinimalText.Block block = text.measure(input);
        return new Size(Math.max(input.get(WIDTH), block.width), height + GAP + block.height);
    }

    /** Letters and the mark below them. */
    private double stripHeight(StyleInput input) {
        return text.scaleFont(input, input.get(LETTER_SIZE)).capitalHeight() + GAP + input.get(MARK_SIZE);
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        double width = contentSize(input).width();
        double height = stripHeight(input);
        double heading = reading.value(input);
        Graphics2D strip = (Graphics2D) g.create();
        strip.translate((width - input.get(WIDTH)) / 2, 0);
        Lettering font = text.scaleFont(input, input.get(LETTER_SIZE));
        if (Double.isFinite(heading)) {
            paintStrip(strip, input, heading, font);
        } else {
            paintLine(strip, input, 0, input.get(WIDTH), font.capitalHeight() / 2);
        }
        strip.dispose();
        double mark = input.get(MARK_SIZE);
        Drawing.pointer(g, width / 2, height - mark, mark, 0, input.color(MinimalDrawing.ACCENT));
        if (input.get(NUMBER)) {
            text.measure(input).draw(g, 0, height + GAP, width, 0.5);
        }
    }

    private void paintStrip(Graphics2D g, StyleInput input, double heading, Lettering font) {
        double width = input.get(WIDTH);
        double half = input.get(RANGE) / 2;
        int step = Integer.parseInt(input.get(STEP).replace("°", ""));
        double middle = font.capitalHeight() / 2;
        double lineStart = 0;
        for (int angle = (int) Math.ceil((heading - half) / step) * step; angle <= heading + half; angle += step) {
            double x = width / 2 + (angle - heading) * width / input.get(RANGE);
            String name = Compass.name(angle);
            font.drawCentered(g, name, x, middle,
                    Drawing.faded(input.color(LETTERS), MinimalDrawing.fade(x, width)));
            double room = font.width(name) / 2 + LETTER_GAP;
            paintLine(g, input, lineStart, x - room, middle);
            lineStart = x + room;
        }
        paintLine(g, input, lineStart, width, middle);
    }

    private static void paintLine(Graphics2D g, StyleInput input, double from, double to, double y) {
        if (to > from) {
            g.setPaint(MinimalDrawing.fadingPaint(input.color(LINE), input.get(WIDTH)));
            g.fill(new Rectangle2D.Double(from, y - input.get(LINE_WIDTH) / 2, to - from, input.get(LINE_WIDTH)));
        }
    }
}
