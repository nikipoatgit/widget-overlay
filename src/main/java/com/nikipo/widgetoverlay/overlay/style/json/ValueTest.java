package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.style.AttitudeReading;
import com.nikipo.widgetoverlay.overlay.style.NumberReading;
import com.nikipo.widgetoverlay.overlay.style.PictureReading;
import com.nikipo.widgetoverlay.overlay.style.Subject;
import com.nikipo.widgetoverlay.overlay.widget.Attitude;
import com.nikipo.widgetoverlay.overlay.widget.MapPosition;
import com.nikipo.widgetoverlay.overlay.widget.Position;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;

import java.util.function.Predicate;

/** What a widget file can ask about the present value. */
enum ValueTest {
    KNOWN, MISSING, NEGATIVE, POSITIVE,
    /** The number with its decimals is zero, or there is none. */
    SHOWN_AS_ZERO,
    // Whether the log has the data. They stay the same during the whole flight, so settings may depend on them.
    HAS_WAYPOINTS, HAS_WANTED;

    Predicate<StyleInput> of(Subject subject) {
        return switch (this) {
            case KNOWN -> known(subject);
            case MISSING -> known(subject).negate();
            // Never true for anything but a single number.
            case NEGATIVE -> input -> subject.reading() instanceof NumberReading number && number.value(input) < 0;
            case POSITIVE -> input -> subject.reading() instanceof NumberReading number && number.value(input) > 0;
            case SHOWN_AS_ZERO -> input -> subject.reading() instanceof NumberReading number
                    && number.text(input).chars().noneMatch(digit -> digit >= '1' && digit <= '9');
            case HAS_WAYPOINTS -> input -> input.value() instanceof MapPosition position
                    && !position.route().waypoints().isEmpty();
            case HAS_WANTED -> input -> input.value() instanceof Attitude attitude && attitude.hasWanted();
        };
    }

    private static Predicate<StyleInput> known(Subject subject) {
        return switch (subject.kind()) {
            case ATTITUDE -> input -> AttitudeReading.attitude(input) != null;
            case POSITION -> input -> input.value() instanceof Position;
            case MAP, STICKS, CHANNELS, SURFACES -> ((PictureReading) subject.reading())::known;
            case STATE, MESSAGE -> input -> input.value() != null;
            default -> input -> Double.isFinite(subject.number().value(input));
        };
    }
}
