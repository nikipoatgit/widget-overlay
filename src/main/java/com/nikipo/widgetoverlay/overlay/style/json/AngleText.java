package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.style.AttitudeReading;
import com.nikipo.widgetoverlay.overlay.style.Compass;
import com.nikipo.widgetoverlay.overlay.style.NumberReading;
import com.nikipo.widgetoverlay.overlay.style.PositionReading;
import com.nikipo.widgetoverlay.overlay.style.Reading;
import com.nikipo.widgetoverlay.overlay.style.Subject;
import com.nikipo.widgetoverlay.overlay.widget.Attitude;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;

import java.util.function.Function;
import java.util.function.ToDoubleFunction;

/** Texts about one angle of a value, for widgets that show several or name a direction. */
enum AngleText {
    /** With the number of "decimals" from the file, such as "-14°". */
    ROLL(Subject.Kind.ATTITUDE),
    PITCH(Subject.Kind.ATTITUDE),
    /** The roll with the side of the lower wing, such as "14° R". */
    BANK(Subject.Kind.ATTITUDE),
    /** With the letter of the direction, such as "19.520851° N". */
    LATITUDE(Subject.Kind.POSITION),
    LONGITUDE(Subject.Kind.POSITION),
    LATITUDE_NUMBER(Subject.Kind.POSITION),
    LONGITUDE_NUMBER(Subject.Kind.POSITION),
    LATITUDE_LETTER(Subject.Kind.POSITION),
    LONGITUDE_LETTER(Subject.Kind.POSITION),
    /** The nearest of the eight main directions, such as "NE". */
    DIRECTION(null);

    /** Null for all kinds with a single number. */
    private final Subject.Kind kind;

    AngleText(Subject.Kind kind) {
        this.kind = kind;
    }

    /** What the text says at a moment, or "--" without a value. */
    Function<StyleInput, String> of(Fields fields) {
        if (kind == null) {
            NumberReading number = fields.numberReading();
            return input -> direction(number.value(input));
        }
        if (fields.kind() != kind) {
            throw fields.error(this + " needs " + kind + " and not " + fields.kind());
        }
        if (kind == Subject.Kind.POSITION) {
            PositionReading position = fields.subject().position();
            return input -> position(position, input);
        }
        ToDoubleFunction<StyleInput> decimals = fields.numberOr("decimals", 0);
        return input -> attitude(input, (int) decimals.applyAsDouble(input));
    }

    private String attitude(StyleInput input, int decimals) {
        Attitude attitude = AttitudeReading.attitude(input);
        if (attitude == null) {
            return Reading.MISSING;
        }
        if (this == BANK) {
            long roll = Math.round(attitude.roll());
            return Math.abs(roll) + "°" + (roll > 0 ? " R" : roll < 0 ? " L" : "");
        }
        return NumberReading.format(this == ROLL ? attitude.roll() : attitude.pitch(), decimals) + "°";
    }

    private String position(PositionReading reading, StyleInput input) {
        String text = name().startsWith("LATITUDE") ? reading.latitude(input) : reading.longitude(input);
        int end = text.lastIndexOf(' ') < 0 ? text.length() : text.lastIndexOf(' ');
        return switch (this) {
            case LATITUDE_NUMBER, LONGITUDE_NUMBER -> text.substring(0, end);
            case LATITUDE_LETTER, LONGITUDE_LETTER -> text.substring(end).strip();
            default -> text;
        };
    }

    private static String direction(double degrees) {
        return Double.isFinite(degrees) ? Compass.name((int) Math.round(degrees / 45) * 45) : Reading.MISSING;
    }
}
