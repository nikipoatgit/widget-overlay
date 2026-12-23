package com.nikipo.ardupilotoverlay.overlay.style;

import com.nikipo.ardupilotoverlay.overlay.widget.Attitude;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.TextProperty;

import java.util.ArrayList;
import java.util.List;

/** Roll and pitch, each with its own correction. */
public final class AttitudeReading implements Reading {

    private static final TextProperty LABEL = new TextProperty("label", "Label", "ROLL / PITCH", Section.CONTENT);
    private static final NumberProperty DECIMALS = NumberReading.decimals(0);
    private static final Adjustment ROLL = Adjustment.named("rollMultiplier", "rollOffset", "Roll");
    private static final Adjustment PITCH = Adjustment.named("pitchMultiplier", "pitchOffset", "Pitch");

    /** The corrected attitude, or null when there is none. */
    public static Attitude attitude(StyleInput input) {
        return input.value() instanceof Attitude raw && Double.isFinite(raw.roll()) && Double.isFinite(raw.pitch())
                ? new Attitude(ROLL.apply(input, raw.roll()), PITCH.apply(input, raw.pitch())) : null;
    }

    public static List<StyleProperty<?>> adjustments() {
        List<StyleProperty<?>> all = new ArrayList<>(ROLL.properties());
        all.addAll(PITCH.properties());
        return all;
    }

    @Override
    public TextProperty label() {
        return LABEL;
    }

    @Override
    public String text(StyleInput input) {
        Attitude attitude = attitude(input);
        int digits = input.get(DECIMALS).intValue();
        return attitude == null ? MISSING : NumberReading.format(attitude.roll(), digits) + "°  /  "
                + NumberReading.format(attitude.pitch(), digits) + "°";
    }

    @Override
    public List<StyleProperty<?>> properties() {
        List<StyleProperty<?>> all = new ArrayList<>(List.of(LABEL, DECIMALS));
        all.addAll(adjustments());
        return all;
    }
}
