package com.nikipo.ardupilotoverlay.overlay.style;

import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

/** Names of compass directions. */
public final class Compass {

    private static final String[] DIRECTIONS = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};

    private Compass() {
    }

    /** The angle between two marks, as the nearest one that divides the circle evenly. */
    public static int step(StyleInput input, NumberProperty property) {
        double wanted = input.get(property);
        int nearest = 5;
        for (int step : new int[]{10, 15, 20, 30, 45, 60, 90}) {
            if (Math.abs(step - wanted) < Math.abs(nearest - wanted)) {
                nearest = step;
            }
        }
        return nearest;
    }

    /** "N" or "SW" for the eight main directions, and the angle for all others. */
    public static String name(int degrees) {
        int angle = Math.floorMod(degrees, 360);
        return angle % 45 == 0 ? DIRECTIONS[angle / 45] : String.valueOf(angle);
    }
}
