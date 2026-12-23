package com.nikipo.ardupilotoverlay.overlay.style.hud;

import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Graphics2D;
import java.util.List;

/** Rising lines, one for each step of the signal; steps that are not reached stay dots. */
final class HudSignalStyle extends HudMeterStyle {

    private static final NumberProperty THICKNESS =
            new NumberProperty(key("hudSignal", "thickness"), "Dot and bar width", 7.0, 2, 24, 1, Section.DETAILS);

    HudSignalStyle(StyleCategory category, Subject subject) {
        super(category, "hudSignal", "Dots and bars", subject, 130, 50, 10);
    }

    @Override
    protected List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = super.contentProperties();
        all.remove(HudLook.lineWidth());
        all.add(THICKNESS);
        return all;
    }

    @Override
    void paintPicture(Graphics2D g, StyleInput input, Size size, double filled, int parts) {
        double thickness = Math.min(input.get(THICKNESS), size.width() / parts * 0.75);
        double lowest = size.height() - thickness / 2;
        double pitch = (size.width() - thickness) / (parts - 1);
        for (int i = 0; i < parts; i++) {
            double x = thickness / 2 + i * pitch;
            double part = Math.max(0, Math.min(1, filled - i));
            double rise = part * (0.2 + 0.8 * i / (parts - 1)) * (size.height() - thickness);
            HudLook.line(g, x, lowest, x, lowest - rise, stepColor(input, filled, parts, i), thickness);
        }
    }
}
