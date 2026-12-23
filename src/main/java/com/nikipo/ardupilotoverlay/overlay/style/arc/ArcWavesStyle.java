package com.nikipo.ardupilotoverlay.overlay.style.arc;

import com.nikipo.ardupilotoverlay.overlay.style.BaseStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.LevelColors;
import com.nikipo.ardupilotoverlay.overlay.style.Limits;
import com.nikipo.ardupilotoverlay.overlay.style.NumberReading;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ChoiceProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

/** Arcs that spread from a point like radio waves and light up with the strength of the signal. */
final class ArcWavesStyle extends BaseStyle {

    private static final String ID = "arcWaves";
    private static final NumberProperty WAVES =
            new NumberProperty(key(ID, "waves"), "Number of waves", 4.0, 2, 6, 1, Section.DETAILS);
    private static final NumberProperty THICKNESS =
            new NumberProperty(key(ID, "thickness"), "Arc width", 10.0, 3, 16, 1, Section.DETAILS);
    private static final NumberProperty SPREAD =
            new NumberProperty(key(ID, "spread"), "Arc length (°)", 90.0, 40, 150, 10, Section.DETAILS);

    private static final double HEIGHT = 108;
    private static final double GAP = 24;

    private final NumberReading reading;
    private final Limits limits;
    private final ArcText text;
    private final ChoiceProperty side;

    ArcWavesStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Signal waves", PanelLook.none());
        this.reading = subject.number();
        this.limits = new Limits(subject);
        this.text = new ArcText(ID, reading, 60);
        this.side = new ChoiceProperty(key(ID, "side"), "Waves on the", subject.right() ? "Right" : "Left",
                List.of("Left", "Right"), Section.LAYOUT);
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(text.properties());
        all.addAll(limits.properties());
        all.addAll(LevelColors.DEFAULT.properties());
        all.addAll(List.of(ArcDrawing.TRACK, side, WAVES, THICKNESS, SPREAD));
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return text.applies(property, input, false);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(wavesWidth(input) + GAP + Math.max(text.lineWidth(input), text.labelWidth(input)), HEIGHT);
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        boolean right = input.get(side).equals("Right");
        double width = contentSize(input).width();
        double waves = wavesWidth(input);
        paintWaves(g, input, right ? width - waves / 2 : waves / 2);

        double textX = right ? width - waves - GAP : waves + GAP;
        double valueHeight = text.valueHeight(input);
        double labelHeight = text.labelHeight(input);
        double gap = labelHeight > 0 ? 16 : 0;
        double top = (HEIGHT - valueHeight - labelHeight - gap) / 2;
        text.paintLabel(g, input, textX, top + labelHeight / 2, right ? ArcText.RIGHT : ArcText.LEFT,
                Double.MAX_VALUE);
        text.paintLine(g, input, right ? textX - text.lineWidth(input) : textX,
                top + labelHeight + gap + valueHeight / 2);
    }

    private void paintWaves(Graphics2D g, StyleInput input, double centerX) {
        double value = reading.value(input);
        double fraction = limits.fraction(input, value);
        double thickness = input.get(THICKNESS);
        double spread = input.get(SPREAD);
        int count = input.get(WAVES).intValue();
        int lit = (int) Math.ceil(fraction * count);
        double outer = HEIGHT - thickness;
        Color color = LevelColors.DEFAULT.of(input, fraction);
        Color track = input.color(ArcDrawing.TRACK);

        Graphics2D fan = (Graphics2D) g.create();
        fan.translate(centerX, HEIGHT - thickness / 2);
        ArcDrawing.dot(fan, 0, 0, thickness, Double.isFinite(value) ? color : track);
        for (int i = 1; i <= count; i++) {
            Drawing.arc(fan, outer * i / count, -spread / 2, spread, thickness, BasicStroke.CAP_ROUND,
                    i <= lit ? color : track);
        }
        fan.dispose();
    }

    private static double wavesWidth(StyleInput input) {
        double half = Math.min(90, input.get(SPREAD) / 2);
        return 2 * ArcDrawing.x(HEIGHT - input.get(THICKNESS), half) + input.get(THICKNESS);
    }
}
