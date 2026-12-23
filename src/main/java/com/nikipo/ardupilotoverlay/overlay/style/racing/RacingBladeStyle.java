package com.nikipo.ardupilotoverlay.overlay.style.racing;

import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.Limits;
import com.nikipo.ardupilotoverlay.overlay.style.NumberReading;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.Reading;
import com.nikipo.ardupilotoverlay.overlay.style.StatusReading;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ChoiceProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.List;

/** A very large number or word above a sharp blade, which also shows the size of the value or the colour of the state. */
final class RacingBladeStyle extends RacingStyle {

    private static final String ID = "racingBlade";
    private static final NumberProperty BLADE_WIDTH =
            new NumberProperty(key(ID, "bladeWidth"), "Blade thickness", 12.0, 2, 40, 1, Section.DETAILS);
    private static final NumberProperty MIN_LENGTH =
            new NumberProperty(key(ID, "minLength"), "Shortest blade", 170.0, 40, 800, 10, Section.LAYOUT);
    private static final FlagProperty FILLS =
            new FlagProperty(key(ID, "fills"), "Blade shows the value", true, Section.DETAILS);

    private static final double LABEL_SPACE = 11;
    private static final double BLADE_SPACE = 13;
    /** Thickness of the thin end compared with the thick one. */
    private static final double TIP = 0.2;

    private final Reading reading;
    private final Limits limits;
    private final boolean state;
    private final boolean signal;
    private final NumberProperty valueSize;
    private final ChoiceProperty align;

    RacingBladeStyle(StyleCategory category, Subject subject, double size) {
        super(category, ID, "Blade", PanelLook.box(PLATE, 6, 18).hidden());
        this.reading = subject.reading();
        this.limits = subject.kind().hasScale() ? new Limits(subject) : null;
        this.state = subject.kind() == Subject.Kind.STATE;
        this.signal = subject.kind() == Subject.Kind.SIGNAL;
        this.valueSize = new NumberProperty(key(ID, "valueSize"), "Value size", size, 16, 200, 2, Section.TEXT);
        this.align = new ChoiceProperty("align", "Align", subject.right() ? "Right" : "Left",
                List.of("Left", "Right"), Section.TEXT);
    }

    @Override
    protected List<StyleProperty<?>> styleProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(reading.properties());
        if (limits != null) {
            all.addAll(limits.properties());
            all.addAll(List.of(FILLS, TRACK));
        }
        if (state) {
            all.addAll(RacingTagStyle.COLORS.properties());
        } else if (signal) {
            all.addAll(RacingCellsStyle.COLORS.properties());
        } else {
            all.add(ACCENT);
        }
        all.addAll(
                List.of(SHOW_LABEL, Drawing.TEXT, LABEL_COLOR, BLADE_WIDTH, MIN_LENGTH, valueSize, LABEL_SIZE, align));
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        if (property == reading.label() || property == LABEL_SIZE || property == LABEL_COLOR) {
            return input.get(SHOW_LABEL);
        }
        return property != TRACK || input.get(FILLS);
    }

    @Override
    Size uprightSize(StyleInput input) {
        RacingNumber number = number(input);
        return new Size(Math.max(input.get(MIN_LENGTH), Math.max(number.width(), labelWidth(input))),
                labelHeight(input) + number.height() + BLADE_SPACE + input.get(BLADE_WIDTH));
    }

    @Override
    void paintUpright(Graphics2D g, StyleInput input) {
        double width = uprightSize(input).width();
        boolean right = input.get(align).equals("Right");
        RacingNumber number = number(input);
        double baseline = labelHeight(input) + number.height();
        if (input.get(SHOW_LABEL)) {
            Lettering font = Lettering.label(input.get(LABEL_SIZE));
            font.draw(g, input.get(reading.label()), right ? width - labelWidth(input) : 0, font.capitalHeight(),
                    input.color(LABEL_COLOR));
        }
        if (right) {
            number.drawRight(g, width, baseline, input.color(Drawing.TEXT));
            // The blade is mirrored, so its thick end is at the edge of the video.
            g.translate(width, 0);
            g.scale(-1, 1);
        } else {
            number.draw(g, 0, baseline, input.color(Drawing.TEXT));
        }
        g.translate(0, baseline + BLADE_SPACE);
        paintBlade(g, input, width);
    }

    private void paintBlade(Graphics2D g, StyleInput input, double length) {
        double filled = 1;
        if (limits != null && input.get(FILLS)) {
            filled = limits.fraction(input, ((NumberReading) reading).value(input));
            paintBlade(g, input, length, filled, 1, input.color(TRACK));
        }
        Color color = reading instanceof StatusReading status
                ? RacingTagStyle.COLORS.of(input, status.level(input))
                : signal ? RacingCellsStyle.COLORS.of(input,
                        limits.fraction(input, ((NumberReading) reading).value(input)))
                        : input.color(ACCENT);
        paintBlade(g, input, length, 0, filled, color);
    }

    /** Paints the blade between two parts of its length. */
    private static void paintBlade(Graphics2D g, StyleInput input, double length, double from, double to, Color color) {
        double thickness = input.get(BLADE_WIDTH);
        Path2D blade = new Path2D.Double();
        blade.moveTo(from * length, 0);
        blade.lineTo(to * length, 0);
        blade.lineTo(to * length, thickness * (1 - (1 - TIP) * to));
        blade.lineTo(from * length, thickness * (1 - (1 - TIP) * from));
        blade.closePath();
        g.setColor(color);
        g.fill(blade);
    }

    private RacingNumber number(StyleInput input) {
        return RacingNumber.of(reading, limits, input, input.get(valueSize));
    }

    private double labelWidth(StyleInput input) {
        return input.get(SHOW_LABEL)
                ? Lettering.label(input.get(LABEL_SIZE)).width(input.get(reading.label())) : 0;
    }

    private double labelHeight(StyleInput input) {
        return input.get(SHOW_LABEL) ? Lettering.label(input.get(LABEL_SIZE)).capitalHeight() + LABEL_SPACE : 0;
    }
}
