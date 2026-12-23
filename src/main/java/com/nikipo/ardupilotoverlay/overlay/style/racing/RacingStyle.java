package com.nikipo.ardupilotoverlay.overlay.style.racing;

import com.nikipo.ardupilotoverlay.overlay.style.BaseStyle;
import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Lettering;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ChoiceProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Graphics2D;
import java.awt.Shape;
import java.util.ArrayList;
import java.util.List;

/** A slanted widget. Subclasses draw it upright, and everything including the background is slanted afterwards. */
abstract class RacingStyle extends BaseStyle {

    static final String PLATE = "#0f1218b3";
    static final String ORANGE = "#ff7a1fff";

    static final ChoiceProperty FONT =
            new ChoiceProperty("racing.font", "Font", "Condensed", Lettering.NAMES, Section.TEXT);
    static final NumberProperty LABEL_SIZE =
            new NumberProperty("racing.labelSize", "Label size", 19.0, 12, 60, 1, Section.TEXT);
    static final FlagProperty SHOW_LABEL = BaseStyle.SHOW_LABEL;
    static final ColorProperty ACCENT = Drawing.accent(ORANGE);
    static final ColorProperty LABEL_COLOR = Drawing.labelColor("#ffffffcc");
    static final ColorProperty TRACK = Drawing.track("#ffffff47");

    RacingStyle(StyleCategory category, String id, String name, PanelLook look) {
        super(category, id, name, look);
    }

    /** The settings of the subclass. Font and slant are added to them. */
    protected abstract List<StyleProperty<?>> styleProperties();

    abstract Size uprightSize(StyleInput input);

    /** Draws inside the rectangle from 0,0 to {@link #uprightSize}. */
    abstract void paintUpright(Graphics2D g, StyleInput input);

    static PanelLook plate() {
        return PanelLook.box(PLATE, 6, 18);
    }

    @Override
    protected final List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(styleProperties());
        all.addAll(List.of(FONT, RacingSlant.ANGLE));
        return all;
    }

    @Override
    protected final Size contentSize(StyleInput input) {
        Size size = uprightSize(input);
        return new Size(size.width() + RacingSlant.factor(input) * size.height(), size.height());
    }

    @Override
    protected final void paintContent(Graphics2D g, StyleInput input) {
        double height = uprightSize(input).height();
        Graphics2D slanted = RacingSlant.slanted(g, input, 0, height);
        slanted.translate(0, -height);
        paintUpright(slanted, input);
        slanted.dispose();
    }

    @Override
    protected final Shape panelShape(StyleInput input, double width, double height) {
        return RacingSlant.panel(input, super.panelShape(input, width, height));
    }

    /** The font of the label, made smaller if the text would not fit. */
    static Lettering labelFont(StyleInput input, String text, double maxWidth) {
        return Lettering.label(input.get(LABEL_SIZE)).fitting(text, maxWidth);
    }
}
