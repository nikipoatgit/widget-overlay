package com.nikipo.ardupilotoverlay.overlay.style.minimal;

import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Limits;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

/** An upright battery drawn with a thin line, filled up to the charge, beside the number. */
final class MinimalBatteryStyle extends MinimalSymbolStyle {

    private static final String ID = "minimalBattery";
    private static final ColorProperty OUTLINE = new ColorProperty(key(ID, "outline"), "Battery line", "#ffffffff",
            Section.COLORS);
    private static final NumberProperty LINE_WIDTH = new NumberProperty(key(ID, "lineWidth"), "Line thickness", 3.0,
            1, 10, 1, Section.DETAILS);

    private final Limits limits;
    private final MinimalFill fill;

    MinimalBatteryStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Battery", subject, 74);
        this.limits = new Limits(subject);
        this.fill = new MinimalFill(subject);
    }

    @Override
    List<StyleProperty<?>> symbolProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(limits.properties());
        all.addAll(fill.properties());
        all.addAll(List.of(OUTLINE, LINE_WIDTH));
        return all;
    }

    @Override
    double proportion() {
        return 0.54;
    }

    @Override
    void paintSymbol(Graphics2D g, StyleInput input, double width, double height) {
        double line = input.get(LINE_WIDTH);
        double corner = width * 0.36;
        double pole = height * 0.06;
        double top = pole + 3;
        g.setColor(input.color(OUTLINE));
        g.fill(new RoundRectangle2D.Double(width * 0.3, 0, width * 0.4, pole, pole, pole));
        Drawing.line(g, new RoundRectangle2D.Double(line / 2, top + line / 2, width - line, height - top - line,
                corner, corner), input.color(OUTLINE), line);

        double value = reading.value(input);
        double fraction = limits.fraction(input, value);
        double inset = line + 4;
        double room = height - top - 2 * inset;
        double level = Double.isFinite(value) ? Math.max(3, room * fraction) : 0;
        double inner = Math.max(0, corner - 2 * inset + line);
        g.setColor(fill.of(input, fraction));
        g.fill(new RoundRectangle2D.Double(inset, height - inset - level, width - 2 * inset, level,
                inner, Math.min(inner, level)));
    }
}
