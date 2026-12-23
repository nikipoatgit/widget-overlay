package com.nikipo.ardupilotoverlay.overlay.style.racing;

import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.MapLook;
import com.nikipo.ardupilotoverlay.overlay.style.MapStyle;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;

import java.awt.Graphics2D;
import java.awt.Shape;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The route as the outline of a race track, with the part already flown in colour. */
final class RacingMapStyle extends MapStyle {

    /** The same setting as {@link Drawing#TRACK}, but clearly visible because it is the track itself. */

    private final boolean slanted;

    RacingMapStyle(StyleCategory category, String id, String name, MapLook look) {
        super(category, id, name,
                look.withColors(RacingStyle.ORANGE, "#ffffffff").withTrack("#ffffffb3").withFont("Condensed"));
        this.slanted = !look.panel().round();
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(super.contentProperties());
        if (slanted) {
            all.add(RacingSlant.ANGLE);
        }
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        if (property == RacingSlant.ANGLE) {
            return hasSlant(input);
        }
        return super.contentApplies(property, input);
    }

    @Override
    protected void paintContent(Graphics2D g, StyleInput input) {
        Map<String, Object> properties = new HashMap<>(input.properties());
        if (hasSlant(input)) {
            // The map takes the part that is inside the slanted panel at every height.
            Size size = contentSize(input);
            double cut = Math.min(size.width() / 2, RacingSlant.factor(input) * size.height());
            properties.put(key(id(), "width"), size.width() - cut);
            properties.put(RacingSlant.ANGLE.key(), 0);
            g.translate(cut / 2, 0);
        }
        super.paintContent(g, new StyleInput(input.value(), properties, input.units()));
    }

    private boolean hasSlant(StyleInput input) {
        return slanted && panelShown(input);
    }

    @Override
    protected Shape panelShape(StyleInput input, double width, double height) {
        Shape shape = super.panelShape(input, width, height);
        return slanted ? RacingSlant.panel(input, shape) : shape;
    }
}
