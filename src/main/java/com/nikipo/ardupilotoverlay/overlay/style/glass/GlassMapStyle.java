package com.nikipo.ardupilotoverlay.overlay.style.glass;

import com.nikipo.ardupilotoverlay.overlay.style.MapLook;
import com.nikipo.ardupilotoverlay.overlay.style.MapStyle;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;

import java.awt.Graphics2D;
import java.awt.Shape;
import java.util.ArrayList;
import java.util.List;

/** The flown path on a pane of smoked glass, either square with the whole flight or a round one that follows. */
final class GlassMapStyle extends MapStyle {

    private final GlassSurface surface;

    private GlassMapStyle(String id, String name, MapLook look) {
        super(StyleCategory.GLASS, id, name, look.withColors(GlassStyle.ICE, "#ffffffff").withFont("Inter"));
        surface = new GlassSurface(id, look.panel());
    }

    static GlassMapStyle wholeFlight() {
        return new GlassMapStyle("map", "Glass map",
                MapLook.wholeFlight(GlassSurface.box(32, 0)).withDetails().withSize(340, 340));
    }

    static GlassMapStyle following() {
        return new GlassMapStyle("glassFollowMap", "Round follow map",
                MapLook.following(GlassSurface.disc(16)).withSize(300, 300));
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
