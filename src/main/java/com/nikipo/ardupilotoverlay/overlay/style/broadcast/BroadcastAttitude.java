package com.nikipo.ardupilotoverlay.overlay.style.broadcast;

import com.nikipo.ardupilotoverlay.overlay.style.AttitudeReading;
import com.nikipo.ardupilotoverlay.overlay.style.NumberReading;
import com.nikipo.ardupilotoverlay.overlay.style.Reading;
import com.nikipo.ardupilotoverlay.overlay.widget.Attitude;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ColorProperty;

import java.awt.Color;
import java.awt.Graphics2D;

/** Parts of the attitude that both attitude styles show in the same way. */
final class BroadcastAttitude {

    static final double SCALE_HEIGHT = 28;
    static final ColorProperty BANK_BAR =
            new ColorProperty("broadcast.bankBar", "Bank bar", Broadcast.LIGHT_BLUE, Section.COLORS);
    private static final int LARGEST_BANK = 60;

    private BroadcastAttitude() {
    }

    /** The angle and the side of the lower wing, such as "14° R". */
    static String bank(StyleInput input) {
        Attitude attitude = AttitudeReading.attitude(input);
        return attitude == null ? Reading.MISSING : text(attitude.roll(), " R", " L");
    }

    static String pitch(StyleInput input) {
        Attitude attitude = AttitudeReading.attitude(input);
        return attitude == null ? Reading.MISSING : NumberReading.format(attitude.pitch(), 0) + "°";
    }

    private static String text(double degrees, String positive, String negative) {
        long rounded = Math.round(degrees);
        return Math.abs(rounded) + "°" + (rounded > 0 ? positive : rounded < 0 ? negative : "");
    }

    /** The fixed aircraft: a solid block for each wing and one for the nose. */
    static void paintWings(Graphics2D g, double outer, double inner, double thickness, Color color) {
        Broadcast.fill(g, -outer, -thickness / 2, outer - inner, thickness, color);
        Broadcast.fill(g, inner, -thickness / 2, outer - inner, thickness, color);
        Broadcast.fill(g, -thickness / 2, -thickness / 2, thickness, thickness, color);
    }

    /** A straight scale of the bank with its middle at the origin, and a bar that grows to the side of the lower wing. */
    static void paintBankScale(Graphics2D g, StyleInput input, double halfWidth, Color color) {
        Attitude attitude = AttitudeReading.attitude(input);
        if (attitude != null) {
            double end = halfWidth * Math.max(-1, Math.min(1, attitude.roll() / LARGEST_BANK));
            Broadcast.fill(g, Math.min(0, end), (SCALE_HEIGHT - 10) / 2, Math.abs(end), 10,
                    input.color(BANK_BAR));
        }
        for (int bank = -LARGEST_BANK; bank <= LARGEST_BANK; bank += 15) {
            double height = bank == 0 ? 18 : 8;
            Broadcast.fill(g, halfWidth * bank / LARGEST_BANK - 1.5, (SCALE_HEIGHT - height) / 2, 3, height, color);
        }
    }
}
