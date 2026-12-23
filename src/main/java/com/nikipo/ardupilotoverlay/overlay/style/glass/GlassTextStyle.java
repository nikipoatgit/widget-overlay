package com.nikipo.ardupilotoverlay.overlay.style.glass;

import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.style.TextLook;
import com.nikipo.ardupilotoverlay.overlay.style.TextStyle;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;

import java.awt.Graphics2D;
import java.awt.Shape;
import java.util.ArrayList;
import java.util.List;

/** Label and value on a plain pane of smoked glass: the standard look of the app. */
final class GlassTextStyle extends TextStyle {

    private static final String ID = "text";
    private static final PanelLook PANEL = GlassSurface.box(22, 22);

    private final GlassSurface surface = new GlassSurface(ID, PANEL);

    /** @param valueSize smaller for long texts such as a position */
    GlassTextStyle(Subject subject, double valueSize) {
        super(StyleCategory.GLASS, ID, "Glass panel", subject,
                new TextLook("None", "Inter", valueSize, 20, "#ffffffff", GlassStyle.SOFT_WHITE, GlassStyle.ICE,
                        PANEL));
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(super.contentProperties());
        all.addAll(GlassSurface.properties());
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        return surface.applies(property, input) && super.contentApplies(property, input);
    }

    @Override
    protected void paintBackground(Graphics2D g, StyleInput input, Shape shape) {
        super.paintBackground(g, input, shape);
        surface.paint(g, input, shape);
    }
}
