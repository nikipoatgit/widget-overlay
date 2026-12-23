package com.nikipo.ardupilotoverlay.overlay.style.launch;

import com.nikipo.ardupilotoverlay.overlay.style.AttitudeReading;
import com.nikipo.ardupilotoverlay.overlay.style.NumberReading;
import com.nikipo.ardupilotoverlay.overlay.widget.Attitude;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

/** Roll and pitch as separate short texts, for styles that show them apart. */
enum LaunchAngle {
    ROLL, PITCH;

    /** The same setting as in {@link AttitudeReading}. */
    static final NumberProperty DECIMALS = NumberReading.decimals(0);

    /** The angle in degrees, or NaN when there is none. */
    double of(StyleInput input) {
        Attitude attitude = AttitudeReading.attitude(input);
        return attitude == null ? Double.NaN : this == ROLL ? attitude.roll() : attitude.pitch();
    }

    String text(StyleInput input) {
        double angle = of(input);
        String number = NumberReading.format(angle, input.get(DECIMALS).intValue());
        return Double.isFinite(angle) ? number + "°" : number;
    }
}
