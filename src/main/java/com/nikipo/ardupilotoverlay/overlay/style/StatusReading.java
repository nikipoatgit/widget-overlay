package com.nikipo.ardupilotoverlay.overlay.style;

import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.TextProperty;

import java.util.List;
import java.util.Set;
import java.util.function.Function;

/**
 * A state shown as words, such as the flight mode.
 *
 * @param level how the state should be judged; chooses its colour
 */
public record StatusReading(TextProperty label, Function<String, Level> level) implements Reading {

    public enum Level {
        NEUTRAL, AUTOMATIC, GOOD, WARNING, BAD
    }

    private static final Set<String> RETURNING = Set.of("RTL", "QRTL", "SMART_RTL", "LAND", "QLAND",
            "SURFACE", "BRAKE", "AVOID_ADSB");
    private static final Set<String> AUTOMATIC = Set.of("AUTO", "GUIDED", "GUIDED_NOGPS", "LOITER", "QLOITER",
            "CIRCLE", "CRUISE", "TAKEOFF", "FOLLOW", "POSHOLD", "THERMAL", "ZIGZAG", "DOCK");

    public StatusReading(String label, Function<String, Level> level) {
        this(new TextProperty("label", "Label", label, Section.CONTENT), level);
    }

    public static Level flightMode(String mode) {
        return RETURNING.contains(mode) ? Level.WARNING
                : AUTOMATIC.contains(mode) ? Level.AUTOMATIC : Level.NEUTRAL;
    }

    public Level level(StyleInput input) {
        return input.value() == null ? Level.NEUTRAL : level.apply(input.value().toString());
    }

    @Override
    public String text(StyleInput input) {
        return input.value() == null ? MISSING : input.value().toString().replace('_', ' ');
    }

    @Override
    public List<StyleProperty<?>> properties() {
        return List.of(label);
    }
}
