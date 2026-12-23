package com.nikipo.ardupilotoverlay.overlay.style.arc;

import com.nikipo.ardupilotoverlay.overlay.style.BaseStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Icon;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ChoiceProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

/** An icon in a small open arc beside label and value. For states the arc has the colour of the state. */
final class ArcBadgeStyle extends BaseStyle {

    private static final String ID = "arcBadge";
    private static final NumberProperty RING =
            new NumberProperty(key(ID, "ring"), "Arc size", 76.0, 40, 160, 4, Section.LAYOUT);
    private static final NumberProperty THICKNESS =
            new NumberProperty(key(ID, "thickness"), "Arc width", 6.0, 2, 16, 1, Section.DETAILS);
    private static final NumberProperty SWEEP =
            new NumberProperty(key(ID, "sweep"), "Arc length (°)", 270.0, 90, 360, 10, Section.DETAILS);
    private static final ColorProperty ICON_COLOR =
            new ColorProperty(key(ID, "iconColor"), "Icon", "#ffffffff", Section.COLORS);

    private static final double GAP = 18;
    private static final double ROW_GAP = 13;

    private final Icon icon;
    private final ArcText text;
    private final ArcStateColor color;
    private final ChoiceProperty side;

    ArcBadgeStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Arc icon", PanelLook.none());
        this.icon = subject.icon();
        this.text = new ArcText(ID, subject.reading(), subject.kind() == Subject.Kind.POSITION ? 36 : 48);
        this.color = new ArcStateColor(subject.reading());
        this.side = new ChoiceProperty(key(ID, "side"), "Icon on the", subject.right() ? "Right" : "Left",
                List.of("Left", "Right"), Section.LAYOUT);
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(text.properties());
        all.addAll(color.properties());
        all.addAll(List.of(ICON_COLOR, side, RING, THICKNESS, SWEEP));
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return text.applies(property, input, false);
    }

    @Override
    protected Size contentSize(StyleInput input) {
        return new Size(input.get(RING) + GAP + Math.max(text.lineWidth(input), text.labelWidth(input)),
                Math.max(input.get(RING), textHeight(input)));
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        boolean right = input.get(side).equals("Right");
        Size size = contentSize(input);
        double ring = input.get(RING);
        double iconSize = ring * 0.5;

        Graphics2D badge = (Graphics2D) g.create();
        badge.translate(right ? size.width() - ring / 2 : ring / 2, size.height() / 2);
        double sweep = input.get(SWEEP);
        Drawing.arc(badge, (ring - input.get(THICKNESS)) / 2, -sweep / 2, sweep, input.get(THICKNESS),
                BasicStroke.CAP_ROUND, color.of(input));
        icon.draw(badge, -iconSize / 2, -iconSize / 2, iconSize, input.color(ICON_COLOR));
        badge.dispose();

        double x = right ? size.width() - ring - GAP : ring + GAP;
        double top = (size.height() - textHeight(input)) / 2;
        text.paintLabel(g, input, x, top + text.labelHeight(input) / 2, right ? ArcText.RIGHT : ArcText.LEFT,
                Double.MAX_VALUE);
        text.paintLine(g, input, right ? x - text.lineWidth(input) : x,
                top + textHeight(input) - text.valueHeight(input) / 2);
    }

    private double textHeight(StyleInput input) {
        double label = text.labelHeight(input);
        return text.valueHeight(input) + (label > 0 ? label + ROW_GAP : 0);
    }
}
