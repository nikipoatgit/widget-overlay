package com.nikipo.ardupilotoverlay.overlay.style.hud;

import com.nikipo.ardupilotoverlay.overlay.style.Drawing;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;

import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;

/** The outline of a battery, filled with upright bars. */
final class HudBatteryStyle extends HudMeterStyle {

    private static final double POLE = 9;
    private static final double INSET = 8;

    HudBatteryStyle(StyleCategory category, Subject subject) {
        super(category, "hudBattery", "Battery outline", subject, 130, 52, 10);
    }

    @Override
    void paintPicture(Graphics2D g, StyleInput input, Size size, double filled, int parts) {
        double lineWidth = input.get(HudLook.lineWidth());
        double body = size.width() - POLE;
        Drawing.line(g, new RoundRectangle2D.Double(0, 0, body, size.height(), 10, 10), lineColor(input), lineWidth);
        HudLook.line(g, size.width(), size.height() * 0.34, size.width(), size.height() * 0.66, lineColor(input),
                lineWidth + 2);

        double inset = INSET + lineWidth / 2;
        double pitch = (body - 2 * inset) / (parts - 0.4);
        for (int i = 0; i < parts; i++) {
            g.setColor(stepColor(input, filled, parts, i));
            g.fill(new Rectangle2D.Double(inset + i * pitch, inset, pitch * 0.6, size.height() - 2 * inset));
        }
    }
}
