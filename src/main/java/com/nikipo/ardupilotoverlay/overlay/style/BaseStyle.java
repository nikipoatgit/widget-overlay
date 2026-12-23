package com.nikipo.ardupilotoverlay.overlay.style;

import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.WidgetStyle;

import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** What all styles share: identity, background, border and shadow. Subclasses only draw the content. */
public abstract class BaseStyle implements WidgetStyle {

    /** These styles are older than the prefixes, and projects were saved with their plain keys. */
    private static final Set<String> WITHOUT_PREFIX = Set.of("text", "horizon");

    public static final FlagProperty SHOW_LABEL = new FlagProperty("showLabel", "Show label", true, Section.CONTENT);

    private final StyleCategory category;
    private final String id;
    private final String name;
    private final Panel panel;

    /** @param id saved in project files; unique among all styles of a widget */
    protected BaseStyle(StyleCategory category, String id, String name, PanelLook look) {
        this.category = category;
        this.id = id;
        this.name = name;
        this.panel = new Panel(key(id, ""), look);
    }

    /** The settings of the content. Background, border, shadow, size and opacity are added to them. */
    protected abstract List<StyleProperty<?>> contentProperties();

    protected abstract Size contentSize(StyleInput input);

    /** Draws inside the rectangle from 0,0 to {@link #contentSize}. */
    protected abstract void paintContent(Graphics2D g, StyleInput input);

    /**
     * Whether a setting of the content changes anything at the moment. Override it when settings depend on
     * others: the colour of a line has no effect while the line is turned off.
     */
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return true;
    }

    /** Whether a mirrored layout is useful. Not for pictures in which left and right have a meaning. */
    protected boolean canFlip() {
        return true;
    }

    /** Fills the background, if it is turned on. The border is drawn separately. */
    protected void paintBackground(Graphics2D g, StyleInput input, Shape shape) {
        g.setColor(panel.color(input));
        g.fill(shape);
    }

    protected boolean panelShown(StyleInput input) {
        return panel.shown(input);
    }

    /** The outline of background and border for a widget of this size. */
    protected Shape panelShape(StyleInput input, double width, double height) {
        return panel.shape(input, width, height);
    }

    /** The part of a shape inside the background, in coordinates of the content. */
    public final Area insidePanel(StyleInput input, Shape part) {
        Size whole = size(input);
        double inset = panel.inset(input);
        Area area = new Area(panelShape(input, whole.width(), whole.height()));
        area.transform(AffineTransform.getTranslateInstance(-inset, -inset));
        area.intersect(new Area(part));
        return area;
    }

    /** Name in the project file for a setting that only this style has. */
    public static String key(String styleId, String name) {
        return WITHOUT_PREFIX.contains(styleId) ? name : styleId + "." + name;
    }

    @Override
    public final StyleCategory category() {
        return category;
    }

    @Override
    public final String id() {
        return id;
    }

    @Override
    public final String name() {
        return name;
    }

    @Override
    public final List<StyleProperty<?>> properties() {
        List<StyleProperty<?>> all = new ArrayList<>(List.of(SIZE, ROTATION, OPACITY));
        if (canFlip()) {
            all.add(FLIPPED);
        }
        // Before the content, so that "Show background" comes first in its section.
        all.addAll(panel.properties());
        all.addAll(contentProperties());
        all.addAll(List.of(SHADOW, SHADOW_BLUR, SHADOW_DISTANCE, SHADOW_COLOR));
        return all;
    }

    @Override
    public final boolean applies(StyleProperty<?> property, StyleInput input) {
        if (property == FLIPPED) {
            return canFlip();
        }
        if (property == SHADOW_BLUR || property == SHADOW_DISTANCE || property == SHADOW_COLOR) {
            return input.get(SHADOW) > 0;
        }
        if (!PositionReading.applies(property, input)) {
            return false;
        }
        return panel.applies(property, input) && contentApplies(property, input);
    }

    @Override
    public final Size size(StyleInput input) {
        Size content = contentSize(input);
        double inset = panel.inset(input);
        return new Size(content.width() + 2 * inset, content.height() + 2 * inset);
    }

    @Override
    public final void paint(Graphics2D g, StyleInput input) {
        Size size = size(input);
        Shape shape = panelShape(input, size.width(), size.height());
        if (panel.shown(input)) {
            paintBackground(g, input, shape);
        }
        if (panel.borderWidth(input) > 0) {
            Drawing.line(g, shape, panel.borderColor(input), panel.borderWidth(input));
        }
        Graphics2D content = (Graphics2D) g.create();
        content.translate(panel.inset(input), panel.inset(input));
        paintContent(content, input);
        content.dispose();
    }
}
