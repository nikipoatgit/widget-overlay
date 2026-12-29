package com.nikipo.widgetoverlay.overlay.style;

import com.nikipo.widgetoverlay.overlay.widget.StyleInput;
import com.nikipo.widgetoverlay.overlay.widget.StyleProperty.NumberProperty;

/** Names of compass directions. */
public final class Compass {

    private static final String[] DIRECTIONS = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};

    private Compass() {
    }

    /** The angle between two marks, as the nearest one that divides the circle evenly. */
    public static int step(StyleInput input, NumberProperty property) {
        return step(input.get(property));
    }

    /** The nearest angle that divides the circle evenly. */
    public static int step(double wanted) {
        int nearest = 5;
        for (int step : new int[]{10, 15, 20, 30, 45, 60, 90}) {
            if (Math.abs(step - wanted) < Math.abs(nearest - wanted)) {
                nearest = step;
            }
        }
        return nearest;
    }

    /** The angle between two marks, but larger if marks would be closer together than a minimum in degrees. */
    public static int step(StyleInput input, NumberProperty property, double minimum) {
        return step(input.get(property), minimum);
    }

    /** The same for an angle that does not come from a setting. */
    public static int step(double wanted, double minimum) {
        int step = step(wanted);
        while (step < minimum) {
            step *= 2;
        }
        return 360 / Math.max(1, 360 / step);
    }

    /** "N" or "SW" for the eight main directions, and the angle for all others. */
    public static String name(int degrees) {
        int angle = Math.floorMod(degrees, 360);
        return angle % 45 == 0 ? DIRECTIONS[angle / 45] : String.valueOf(angle);
    }
}
