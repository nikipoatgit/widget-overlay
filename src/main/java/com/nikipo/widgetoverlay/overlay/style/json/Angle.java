package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.style.AttitudeReading;
import com.nikipo.widgetoverlay.overlay.style.NumberReading;
import com.nikipo.widgetoverlay.overlay.style.Subject;
import com.nikipo.widgetoverlay.overlay.widget.Attitude;
import com.nikipo.widgetoverlay.overlay.widget.MapPosition;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;
import com.nikipo.widgetoverlay.overlay.widget.Surfaces;
import com.nikipo.widgetoverlay.overlay.widget.Target;

import java.util.function.ToDoubleFunction;

/** The angles that turn parts of a widget. */
enum Angle {
    /** The number that the widget shows, usually a direction. */
    VALUE,
    ROLL,
    PITCH,
    /** Where the aircraft on a map flies to. */
    MAP_HEADING,
    /** Where the target is, from the nose and positive to the right. */
    TARGET,
    // Commands to control surfaces, from -1 to 1. They are no angles, but move and turn parts in the same way.
    AILERON,
    ELEVATOR,
    RUDDER,
    /** From 0 to 1. */
    FLAP;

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
        if (angle == TARGET) {
            if (fields.kind() != Subject.Kind.WAYPOINT) {
                throw fields.error(name, "needs a target, which " + fields.kind() + " does not have");
            }
            return input -> input.value() instanceof Target target ? target.direction() : Double.NaN;
        }
        if (angle.compareTo(AILERON) >= 0) {
            if (fields.kind() != Subject.Kind.SURFACES) {
                throw fields.error(name, "needs control surfaces, which " + fields.kind() + " does not have");
            }
            return input -> input.value() instanceof Surfaces surfaces ? angle.of(surfaces) : Double.NaN;
        }
        if (fields.kind() != Subject.Kind.ATTITUDE) {
            throw fields.error(name, "needs roll and pitch, which " + fields.kind() + " does not have");
        }
        return input -> {
            Attitude attitude = AttitudeReading.attitude(input);
            return attitude == null ? Double.NaN : angle == ROLL ? attitude.roll() : attitude.pitch();
        };
    }

    private double of(Surfaces surfaces) {
        return switch (this) {
            case AILERON -> surfaces.aileron();
            case ELEVATOR -> surfaces.elevator();
            case RUDDER -> surfaces.rudder();
            case FLAP -> surfaces.flap();
            default -> throw new IllegalStateException(name());
        };
    }
}
