package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.style.BaseStyle;
import com.nikipo.widgetoverlay.overlay.style.PanelLook;
import com.nikipo.widgetoverlay.overlay.style.Subject;
import com.nikipo.widgetoverlay.overlay.widget.StyleCategory;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;
import com.nikipo.widgetoverlay.overlay.widget.StyleProperty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

/** A style from a widget file. */
final class JsonStyle extends BaseStyle {

    private static final double LARGEST = 10_000;

    /** What it was made for, so that tests can make the same style in another way. */
    final Subject subject;
    private final Function<StyleInput, Color> panelTint;
    private final double belowPanel;
    private final ToDoubleFunction<StyleInput> panelSlant;
    private final ArcBand panelArc;
    private final boolean flips;
    private final PanelOutline outline;
    private final List<StyleProperty<?>> settings;
    private final Map<String, Predicate<StyleInput>> conditions;
    private final Part content;

    /**
     * @param panelTint  a colour on top of the background, or null
     * @param belowPanel height at the bottom that has no background
     * @param panelSlant degrees by which the background leans to the right
     * @param panelArc   the shape of the background if it is a part of a ring, or null
     * @param flips      whether a mirrored layout is useful
     * @param outline    another shape of the background, or null
     * @param conditions when a setting changes anything, by key; always if there is none
     */
    JsonStyle(StyleCategory category, String id, String name, PanelLook look, Function<StyleInput, Color> panelTint,
              double belowPanel, ToDoubleFunction<StyleInput> panelSlant, ArcBand panelArc, boolean flips,
              PanelOutline outline, Subject subject,
              List<StyleProperty<?>> settings, Map<String, Predicate<StyleInput>> conditions,
              Part content) {
        super(category, id, name, look);
        this.panelTint = panelTint;
        this.belowPanel = belowPanel;
        this.panelSlant = panelSlant;
        this.panelArc = panelArc;
        this.flips = flips;
        this.outline = outline;
        this.subject = subject;
        this.settings = settings;
        this.conditions = conditions;
        this.content = content;
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        return settings;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        Predicate<StyleInput> condition = conditions.get(property.key());
        return Glass.applies(property, input, panelShown(input)) && (condition == null || condition.test(input));
    }

    @Override
    protected boolean canFlip() {
        return flips;
    }

    @Override
    protected Shape panelShape(StyleInput input, double width, double height) {
        double panelHeight = height - belowPanel;
        Shape usual = super.panelShape(input, width, panelHeight);
        Shape shape = panelArc != null ? panelArc.outline(input, usual, width)
                : outline == null ? usual : outline.shape(input, usual, width, panelHeight,
                        (height - contentSize(input).height()) / 2);
        return SlantedPart.inSameRoom(shape, panelSlant.applyAsDouble(input));
    }

    @Override
    protected void paintBackground(Graphics2D g, StyleInput input, Shape shape) {
        super.paintBackground(g, input, shape);
        if (settings.containsAll(Glass.SETTINGS)) {
            Glass.paint(g, input, shape);
        }
        if (panelTint != null) {
            g.setColor(panelTint.apply(input));
            g.fill(shape);
        }
    }

    @Override
    protected Size contentSize(StyleInput input) {
        Size size = content.size(input);
        // Files come from the internet, and a mistake must not need more memory than there is.
        return new Size(Math.max(0, Math.min(LARGEST, size.width())), Math.max(0, Math.min(LARGEST, size.height())));
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        PanelEdge.set(g, this, input);
        content.paint(g, input);
    }
}
