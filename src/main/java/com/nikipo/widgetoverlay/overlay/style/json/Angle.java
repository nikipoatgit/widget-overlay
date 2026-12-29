package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.style.AttitudeReading;
import com.nikipo.widgetoverlay.overlay.style.NumberReading;
import com.nikipo.widgetoverlay.overlay.style.Subject;
import com.nikipo.widgetoverlay.overlay.widget.Attitude;
import com.nikipo.widgetoverlay.overlay.widget.MapPosition;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;

import java.util.function.ToDoubleFunction;

/** The angles that turn parts of a widget. */
enum Angle {
    /** The number that the widget shows, usually a direction. */
    VALUE,
    ROLL,
    PITCH,
    /** Where the aircraft on a map flies to. */
    MAP_HEADING;

    /** Reads the field as one of the angles. The result is NaN while there is no value. */
    static ToDoubleFunction<StyleInput> read(Fields fields, String name) {
        Angle angle = fields.word(name, Angle.class);
        if (angle == VALUE) {
            NumberReading reading = fields.numberReading();
            return reading::value;
        }
        if (angle == MAP_HEADING) {
            if (fields.kind() != Subject.Kind.MAP) {
                throw fields.error(name, "needs a route, which " + fields.kind() + " does not have");
            }
            return input -> input.value() instanceof MapPosition position ? position.heading() : Double.NaN;
        }
        if (fields.kind() != Subject.Kind.ATTITUDE) {
            throw fields.error(name, "needs roll and pitch, which " + fields.kind() + " does not have");
        }
        return input -> {
            Attitude attitude = AttitudeReading.attitude(input);
            return attitude == null ? Double.NaN : angle == ROLL ? attitude.roll() : attitude.pitch();
        };
    }
}
