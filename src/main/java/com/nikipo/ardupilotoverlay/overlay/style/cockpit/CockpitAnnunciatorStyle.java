package com.nikipo.ardupilotoverlay.overlay.style.cockpit;

import com.nikipo.ardupilotoverlay.overlay.style.BaseStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.StatusReading;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ChoiceProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

/** An annunciator: a small caption over the state. States that need attention light up the whole field. */
final class CockpitAnnunciatorStyle extends BaseStyle {

    private static final String ID = "cockpitAnnunciator";
    private static final ChoiceProperty LIGHT = new ChoiceProperty(key(ID, "light"), "Light up", "Warnings",
            List.of("Warnings", "Always", "Never"), Section.DETAILS);
    private static final ColorProperty DARK_TEXT =
            new ColorProperty(key(ID, "litText"), "Text when lit", "#0b121bff", Section.COLORS);
    private static final ColorProperty FIELD =
            new ColorProperty(key(ID, "field"), "Field", "#ffffff1f", Section.COLORS);
    private static final NumberProperty WIDTH =
            new NumberProperty(key(ID, "width"), "Smallest width", 150.0, 60, 600, 10, Section.LAYOUT);
    private static final NumberProperty TEXT_SIZE =
            new NumberProperty(key(ID, "textSize"), "Text size", 32.0, 18, 80, 2, Section.TEXT);
    private static final ChoiceProperty FONT = CockpitStyle.font(ID);

    private static final double CAPTION = 26;
    private static final double SIDE = 16;

    private final StatusReading reading;

    CockpitAnnunciatorStyle(StyleCategory category, Subject subject) {
        super(category, ID, "Annunciator", PanelLook.box(CockpitStyle.GLASS, 8, 8));
        this.reading = subject.status();
    }

    /** Both sides look the same. */
    @Override
    protected boolean canFlip() {
        return false;
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(reading.properties());
        all.addAll(List.of(SHOW_LABEL, LIGHT, WIDTH));
        all.addAll(CockpitStyle.STATES.properties());
        all.addAll(List.of(DARK_TEXT, FIELD, CockpitStyle.LABEL_COLOR, FONT, TEXT_SIZE));
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        if (property == DARK_TEXT) {
            return !input.get(LIGHT).equals("Never");
        }
        if (property == FIELD) {
            return !input.get(LIGHT).equals("Always");
        }
        return property != reading.label() && property != CockpitStyle.LABEL_COLOR || input.get(SHOW_LABEL);
    }

    private boolean lit(StyleInput input) {
        StatusReading.Level level = reading.level(input);
        return switch (input.get(LIGHT)) {
            case "Always" -> input.value() != null;
            case "Never" -> false;
            default -> level == StatusReading.Level.WARNING || level == StatusReading.Level.BAD;
        };
    }

    private static double caption(StyleInput input) {
        return input.get(SHOW_LABEL) ? CAPTION : 0;
    }

    @Override
    protected Size contentSize(StyleInput input) {
        Lettering font = Lettering.of(input.get(FONT), input.get(TEXT_SIZE));
        double label = input.get(SHOW_LABEL) ? Lettering.label(18).width(input.get(reading.label())) + 8 : 0;
        double width = Math.max(font.width(reading.text(input)) + 2 * SIDE, Math.max(label, input.get(WIDTH)));
        return new Size(width, caption(input) + font.capitalHeight() + 26);
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        Size size = contentSize(input);
        double top = caption(input);
        boolean lit = lit(input);
        Color color = CockpitStyle.STATES.of(input, reading.level(input));
        if (input.get(SHOW_LABEL)) {
            Lettering.label(18).drawCentered(g, input.get(reading.label()), size.width() / 2, 9,
                    input.color(CockpitStyle.LABEL_COLOR));
        }
        g.setColor(lit ? color : input.color(FIELD));
        g.fill(new RoundRectangle2D.Double(0, top, size.width(), size.height() - top, 8, 8));
        Lettering.of(input.get(FONT), input.get(TEXT_SIZE)).drawCentered(g, reading.text(input), size.width() / 2,
                (top + size.height()) / 2, lit ? input.color(DARK_TEXT) : color);
    }
}
