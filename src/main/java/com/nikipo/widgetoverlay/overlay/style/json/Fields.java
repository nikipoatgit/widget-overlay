package com.nikipo.widgetoverlay.overlay.style.json;

import com.fasterxml.jackson.databind.JsonNode;
import com.nikipo.widgetoverlay.overlay.style.Drawing;
import com.nikipo.widgetoverlay.overlay.style.Icon;
import com.nikipo.widgetoverlay.overlay.style.Lettering;
import com.nikipo.widgetoverlay.overlay.style.Limits;
import com.nikipo.widgetoverlay.overlay.style.NumberReading;
import com.nikipo.widgetoverlay.overlay.style.Panel;
import com.nikipo.widgetoverlay.overlay.style.Reading;
import com.nikipo.widgetoverlay.overlay.style.StateColors;
import com.nikipo.widgetoverlay.overlay.style.StatusReading;
import com.nikipo.widgetoverlay.overlay.style.Subject;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;
import com.nikipo.widgetoverlay.overlay.widget.StyleProperty;
import com.nikipo.widgetoverlay.overlay.widget.StyleProperty.ChoiceProperty;
import com.nikipo.widgetoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.widgetoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.widgetoverlay.overlay.widget.StyleProperty.NumberProperty;
import com.nikipo.widgetoverlay.overlay.widget.StyleProperty.TextProperty;

import java.awt.Color;
import java.awt.Shape;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.BiFunction;
import java.util.function.DoubleBinaryOperator;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import java.util.function.ToIntFunction;

/**
 * Reads one object of a widget file and complains about everything it does not know.
 *
 * <p>A value that begins with "$" is a setting of the user. Every value may also be a list of cases,
 * [{"for": ..., "is": ...}, {"is": ...}], of which the first that suits the subject counts.
 */
final class Fields {

    /** The fonts that a choice without own options offers. */
    static final List<String> FONTS = Lettering.NAMES;

    private static final int LARGEST = 1_000_000;

    private final JsonNode node;
    private final String place;
    private final StyleSettings settings;
    private final Set<String> used = new HashSet<>();

    /** @param settings null while nothing depends on the subject or on settings */
    Fields(JsonNode node, String place, StyleSettings settings) {
        this.node = node;
        this.place = place;
        this.settings = settings;
        if (!node.isObject()) {
            throw error("must be an object");
        }
    }

    static <T> T read(JsonNode node, String place, StyleSettings settings, Function<Fields, T> reader) {
        return new Fields(node, place, settings).read(reader);
    }

    private <T> T read(Function<Fields, T> reader) {
        T result = reader.apply(this);
        Set<String> unknown = new TreeSet<>();
        node.fieldNames().forEachRemaining(unknown::add);
        unknown.removeAll(used);
        if (!unknown.isEmpty()) {
            throw error("unknown field " + String.join(", ", unknown));
        }
        return result;
    }

    IllegalArgumentException error(String message) {
        return new IllegalArgumentException(place.strip() + " " + message);
    }

    IllegalArgumentException error(String name, String message) {
        return new IllegalArgumentException(place(name) + " " + message);
    }

    private String place(String name) {
        return place + (place.endsWith(" ") ? "" : ".") + name;
    }

    boolean isObject(String name) {
        return take(name).isObject();
    }

    boolean has(String name) {
        return node.has(name);
    }

    /** Marks fields that were read before. */
    void used(String... names) {
        used.addAll(List.of(names));
    }

    // ---- The structure

    <T> T object(String name, Function<Fields, T> reader) {
        return read(take(name), place(name), settings, reader);
    }

    /** Reads the objects of a list that are meant for the subject. */
    <T> List<T> list(String name, Function<Fields, T> reader) {
        List<T> result = new ArrayList<>();
        JsonNode list = takeList(name);
        for (int i = 0; i < list.size(); i++) {
            Fields one = new Fields(list.get(i), place(name) + "[" + i + "]", settings);
            if (one.suits()) {
                result.add(one.read(reader));
            }
        }
        return result;
    }

    private JsonNode take(String name) {
        used.add(name);
        JsonNode value = node.get(name);
        if (value == null) {
            throw error(name, "is missing");
        }
        return value.isArray() && value.path(0).has("is") ? firstSuitable(name, value) : value;
    }

    private JsonNode takeList(String name) {
        JsonNode list = take(name);
        if (!list.isArray()) {
            throw error(name, "must be a list");
        }
        return list;
    }

    private JsonNode firstSuitable(String name, JsonNode cases) {
        JsonNode found = null;
        for (int i = 0; i < cases.size(); i++) {
            Fields one = new Fields(cases.get(i), place(name) + "[" + i + "]", settings);
            boolean suits = one.suits();
            JsonNode value = one.read(it -> it.take("is"));
            if (found == null && suits) {
                found = value;
            }
        }
        if (found == null) {
            throw error(name, "has no case for " + settings.subject().kind());
        }
        return found;
    }

    /** Whether the object is meant for the subject. Without "for" it is meant for all. */
    private boolean suits() {
        return !has("for") || object("for", test -> {
            Subject subject = settings.subject();
            boolean kind = !test.has("kinds") || test.words("kinds", Subject.Kind.class).contains(subject.kind());
            boolean side = !test.has("right") || test.flag("right") == subject.right();
            boolean unit = !test.has("unit") || test.flag("unit") == (subject.reading() instanceof NumberReading number
                    && !number.usualUnit().isEmpty() && !isDegrees(number.usualUnit()));
            // Coordinates have many digits.
            boolean digits = !test.has("manyDecimals")
                    || test.flag("manyDecimals") == (subject.reading() instanceof NumberReading number
                            && number.decimals().defaultValue() > 3);
            // Speed and height need other scales, for example.
            boolean icon = !test.has("icon") || test.word("icon", Icon.class) == subject.icon();
            return kind && side && unit && digits && icon;
        });
    }

    static boolean isDegrees(String unit) {
        return unit.startsWith("°");
    }

    // ---- Values that never change

    String text(String name) {
        return text(name, take(name));
    }

    private String text(String name, JsonNode value) {
        if (!value.isTextual()) {
            throw error(name, "must be a text");
        }
        return value.textValue();
    }

    List<String> texts(String name) {
        List<String> result = new ArrayList<>();
        takeList(name).forEach(value -> result.add(text(name, value)));
        return List.copyOf(result);
    }

    <E extends Enum<E>> E word(String name, Class<E> type) {
        return word(name, text(name), type);
    }

    <E extends Enum<E>> List<E> words(String name, Class<E> type) {
        return texts(name).stream().map(value -> word(name, value, type)).toList();
    }

    private <E extends Enum<E>> E word(String name, String value, Class<E> type) {
        return Arrays.stream(type.getEnumConstants()).filter(one -> one.name().equals(value)).findFirst()
                .orElseThrow(() -> error(name, "must be one of " + Arrays.toString(type.getEnumConstants())));
    }

    boolean flag(String name) {
        JsonNode value = take(name);
        if (!value.isBoolean()) {
            throw error(name, "must be true or false");
        }
        return value.booleanValue();
    }

    double constant(String name) {
        return constant(name, take(name));
    }

    private double constant(String name, JsonNode value) {
        if (!value.isNumber() || !Double.isFinite(value.doubleValue())) {
            throw error(name, "must be a number");
        }
        if (Math.abs(value.doubleValue()) > LARGEST) {
            throw error(name, "must be from " + -LARGEST + " to " + LARGEST);
        }
        return value.doubleValue();
    }

    String hexColor(String name) {
        String color = text(name);
        if (!color.matches("#[0-9a-fA-F]{8}")) {
            throw error(name, "must be a colour like #rrggbbaa");
        }
        return color;
    }

    /** A number, or one that comes from what the widget shows: {"subject": "step", "times": 5, "plus": 1}. "atLeast"
     * counts before the other two. */
    double subjectNumber(String name) {
        if (!take(name).isObject()) {
            return constant(name);
        }
        return object(name, Fields::ofSubject);
    }

    private double ofSubject() {
        Subject subject = settings.subject();
        double range = subject.max() - subject.min();
        String source = text("subject");
        double number = switch (source) {
            case "min" -> subject.min();
            case "max" -> subject.max();
            case "largest" -> Math.max(Math.abs(subject.min()), Math.abs(subject.max()));
            case "step" -> subject.step();
            // How many digits the usual highest value has.
            case "digits" -> String.valueOf((long) subject.max()).length();
            // At most eight steps, so the numbers around a dial have room.
            case "dialStep" -> range / subject.step() > 8 ? 2 * subject.step() : subject.step();
            // Into how many parts the steps divide the scale, or half as many if there are more than six.
            case "divisions" -> {
                double divisions = Math.max(1, Math.rint(range / subject.step()));
                yield divisions > 6 ? Math.rint(divisions / 2) : divisions;
            }
            // The same, but thirds when the steps do not fit, which gives round numbers for the voltage of a battery.
            case "evenDivisions" -> {
                double divisions = range / subject.step();
                yield divisions != Math.rint(divisions) ? 3 : divisions > 6 ? (int) (divisions / 2) : divisions;
            }
            // At most five parts.
            case "fewDivisions" -> {
                double divisions = Math.max(1, Math.rint(range / subject.step()));
                yield divisions > 5 ? Math.ceil(divisions / 2) : divisions;
            }
            default -> throw error("subject", "there is no \"" + source + "\"");
        };
        number = Math.max(number, has("atLeast") ? constant("atLeast") : number);
        double result = (has("times") ? constant("times") : 1) * number + (has("plus") ? constant("plus") : 0);
        if (!Double.isFinite(result)) {
            throw error("subject", "\"" + source + "\" does not suit " + subject.kind());
        }
        return result;
    }

    // ---- Values that may be a setting

    /**
     * A number, a setting with numbers, {"subject": ...} as in {@link #subjectNumber}, or a setting with changes:
     * {"setting": "$key", "times": 0.5, "plus": 10, "atLeast": 20, "atMost": 90}. The last three may be such
     * numbers too, and "plus" also a list of them. Or one of two numbers:
     * {"when": "$flag", "number": 8, "otherwise": 14}.
     * {"arc": ...} and {"capitalsOf": ...} measure, see {@link #arcAmount} and {@link #textAmount}.
     */
    ToDoubleFunction<StyleInput> number(String name) {
        return number(name, take(name), Double.NEGATIVE_INFINITY);
    }

    /** A whole number of parts to draw, from 1 to the highest number that still makes sense. */
    ToIntFunction<StyleInput> count(String name, int most) {
        Amount amount = amount(name, take(name));
        checkLowest(name, amount.low, 1);
        if (amount.high > most) {
            throw error(name, "must be at most " + most);
        }
        return input -> (int) amount.value.applyAsDouble(input);
    }

    /** Like {@link #number(String)}, or the other value if the field is left out. */
    ToDoubleFunction<StyleInput> numberOr(String name, double other) {
        return has(name) ? number(name) : input -> other;
    }

    /** @param lowest what the value must never go below, because the drawing would not end or make no sense */
    ToDoubleFunction<StyleInput> numberFrom(double lowest, String name) {
        return number(name, take(name), lowest);
    }

    /** @param highest what the value must never exceed */
    ToDoubleFunction<StyleInput> numberTo(double highest, String name) {
        Amount amount = amount(name, take(name));
        if (amount.high > highest) {
            throw error(name, "must be at most " + highest);
        }
        return amount.value;
    }

    List<ToDoubleFunction<StyleInput>> numbers(String name) {
        List<ToDoubleFunction<StyleInput>> result = new ArrayList<>();
        takeList(name).forEach(value -> result.add(number(name, value, Double.NEGATIVE_INFINITY)));
        return result;
    }

    /** @param low the lowest value that the user can reach, and high the highest */
    private record Amount(ToDoubleFunction<StyleInput> value, double low, double high) {

        static Amount of(double constant) {
            return new Amount(input -> constant, constant, constant);
        }

        Amount times(double factor) {
            return new Amount(input -> value.applyAsDouble(input) * factor, Math.min(low * factor, high * factor),
                    Math.max(low * factor, high * factor));
        }

        Amount with(Amount other, DoubleBinaryOperator operator) {
            return new Amount(
                    input -> operator.applyAsDouble(value.applyAsDouble(input), other.value.applyAsDouble(input)),
                    operator.applyAsDouble(low, other.low), operator.applyAsDouble(high, other.high));
        }
    }

    private ToDoubleFunction<StyleInput> number(String name, JsonNode value, double lowest) {
        Amount amount = amount(name, value);
        checkLowest(name, amount.low, lowest);
        return amount.value;
    }

    private Amount amount(String name, JsonNode value) {
        if (value.isObject() && value.has("subject")) {
            return Amount.of(read(value, place(name), settings, Fields::ofSubject));
        }
        if (value.isObject() && value.has("when")) {
            return read(value, place(name), settings, Fields::eitherNumber);
        }
        if (value.isObject() && value.has("arc")) {
            return read(value, place(name), settings, Fields::arcAmount);
        }
        if (value.isObject() && (value.has("capitalsOf") || value.has("widthOf"))) {
            return read(value, place(name), settings, Fields::textAmount);
        }
        return value.isObject() ? read(value, place(name), settings, Fields::changedSetting) : plainAmount(name, value);
    }

    /** What can be measured of an arc whose middle is at the top. All follow the middle of its line. */
    private enum ArcMeasure {
        /** Of the arc with this width. */
        RADIUS,
        WIDTH, HEIGHT,
        /** The distance between both ends, which is less than the width of a long arc. */
        OPENING
    }

    /**
     * Sizes around an arc that the user can bend: {"arc": "RADIUS", "width": 200, "sweep": "$bend"}, or "WIDTH",
     * "HEIGHT" or "OPENING" with the radius instead of the width.
     */
    private Amount arcAmount() {
        ArcMeasure measure = word("arc", ArcMeasure.class);
        Amount sweep = amount("sweep", take("sweep"));
        if (sweep.low < 1 || sweep.high > (measure == ArcMeasure.RADIUS ? 180 : 360)) {
            throw error("sweep", "must be from 1 to " + (measure == ArcMeasure.RADIUS ? 180 : 360));
        }
        if (measure == ArcMeasure.RADIUS) {
            Amount width = amount("width", take("width"));
            Amount half = sweep.with(Amount.of(0), (angle, none) -> 1 / Math.sin(Math.toRadians(angle / 2)));
            // A longer arc of the same width has a smaller radius.
            return width.with(new Amount(half.value, half.high, half.low), (length, factor) -> length / 2 * factor);
        }
        Amount radius = amount("radius", take("radius"));
        if (measure == ArcMeasure.OPENING) {
            return new Amount(input -> 2 * radius.value.applyAsDouble(input)
                    * Math.sin(Math.toRadians(sweep.value.applyAsDouble(input) / 2)), 0, 2 * radius.high);
        }
        return radius.with(sweep, measure == ArcMeasure.WIDTH
                ? (distance, angle) -> 2 * distance * Math.sin(Math.toRadians(Math.min(90, angle / 2)))
                : (distance, angle) -> distance * (1 - Math.cos(Math.toRadians(angle / 2))));
    }

    /** What can be measured before it is drawn. */
    private enum MeasuredText {
        /** The wider one of the minimum and the maximum. */
        SCALE_ENDS,
        /** What the field "text" says. */
        FIXED
    }

    /**
     * Sizes of a text: {"capitalsOf": "$valueSize", "font": "Outfit"} is the height of its capital letters, and
     * {"widthOf": "SCALE_ENDS", "font": "Outfit", "size": 18} its width.
     */
    private Amount textAmount() {
        Typeface typeface = Typeface.read(this);
        if (has("capitalsOf")) {
            Amount size = amount("capitalsOf", take("capitalsOf"));
            return new Amount(input -> typeface.of(input, size.value.applyAsDouble(input)).capitalHeight(), 0,
                    size.high);
        }
        MeasuredText measured = word("widthOf", MeasuredText.class);
        ToDoubleFunction<StyleInput> size = numberFrom(1, "size");
        if (measured == MeasuredText.FIXED) {
            String text = text("text");
            return new Amount(input -> typeface.of(input, size.applyAsDouble(input)).width(text), 0, LARGEST);
        }
        Limits limits = limits();
        return new Amount(input -> {
            Lettering lettering = typeface.of(input, size.applyAsDouble(input));
            return Math.max(lettering.width(limits.numberAt(input, 0)), lettering.width(limits.numberAt(input, 1)));
        }, 0, LARGEST);
    }

    private Amount eitherNumber() {
        Predicate<StyleInput> when = condition("when");
        Amount one = amount("number", take("number"));
        Amount other = amount("otherwise", take("otherwise"));
        return new Amount(input -> (when.test(input) ? one : other).value.applyAsDouble(input),
                Math.min(one.low, other.low), Math.max(one.high, other.high));
    }

    private Amount changedSetting() {
        Amount amount = amount("setting", take("setting"));
        if (has("times")) {
            amount = amount.times(constant("times"));
        }
        if (has("plus")) {
            JsonNode plus = take("plus");
            for (JsonNode one : plus.isArray() ? plus : List.of(plus)) {
                amount = amount.with(amount("plus", one), Double::sum);
            }
        }
        if (has("atLeast")) {
            amount = amount.with(amount("atLeast", take("atLeast")), Math::max);
        }
        return has("atMost") ? amount.with(amount("atMost", take("atMost")), Math::min) : amount;
    }

    /** A constant or a setting without changes. */
    private Amount plainAmount(String name, JsonNode value) {
        if (value.isTextual() && value.textValue().startsWith("$")
                && settings.get(value.textValue().substring(1)) instanceof ChoiceProperty choice) {
            return numberChoice(name, choice);
        }
        if (value.isTextual()) {
            NumberProperty setting = setting(name, value.textValue(), NumberProperty.class);
            return new Amount(input -> input.get(setting), setting.min(), setting.max());
        }
        return Amount.of(constant(name, value));
    }

    /** A choice between numbers, such as "45°" and "90°". */
    private Amount numberChoice(String name, ChoiceProperty choice) {
        for (String option : choice.options()) {
            if (!option.matches("\\d{1,6}°?")) {
                throw error(name, "needs a number, but the setting \"" + choice.key() + "\" offers " + option);
            }
        }
        return new Amount(input -> degrees(input.get(choice)),
                choice.options().stream().mapToDouble(Fields::degrees).min().orElseThrow(),
                choice.options().stream().mapToDouble(Fields::degrees).max().orElseThrow());
    }

    private static double degrees(String option) {
        return Double.parseDouble(option.replace("°", ""));
    }

    private void checkLowest(String name, double value, double lowest) {
        if (value < lowest) {
            throw error(name, "must be at least " + lowest);
        }
    }

    /**
     * A colour, a colour setting, or an object with one of these:
     * "color": such a colour, "of": "LEVEL" for how full the scale is, or "of": "STATE" for the state.
     * It may have an "opacity" and "withoutValue", an opacity that counts on top while the value is missing.
     * With "when", another colour from "otherwise" is used while the condition is not met.
     */
    Function<StyleInput, Color> color(String name) {
        if (take(name).isObject()) {
            return object(name, Fields::changedColor);
        }
        String value = text(name);
        // Read like a setting that the user cannot change.
        ColorProperty setting = value.startsWith("$") ? setting(name, value, ColorProperty.class)
                : new ColorProperty("", "", hexColor(name), null);
        return input -> input.color(setting);
    }

    /** What a colour can depend on. */
    private enum ColorSource {
        LEVEL, STATE
    }

    private Function<StyleInput, Color> changedColor() {
        Function<StyleInput, Color> color = has("of") ? sourceColor() : color("color");
        ToDoubleFunction<StyleInput> opacity = has("opacity") ? opacitySetting() : input -> 1;
        double missing = has("withoutValue") ? opacity("withoutValue") : 1;
        Predicate<StyleInput> known = ValueTest.KNOWN.of(settings.subject());
        Predicate<StyleInput> when = condition("when");
        Function<StyleInput, Color> otherwise = has("when") ? color("otherwise") : color;
        return input -> when.test(input) ? Drawing.faded(color.apply(input),
                opacity.applyAsDouble(input) * (known.test(input) ? 1 : missing)) : otherwise.apply(input);
    }

    private ToDoubleFunction<StyleInput> opacitySetting() {
        Amount amount = amount("opacity", take("opacity"));
        if (amount.low < 0 || amount.high > 1) {
            throw error("opacity", "must be from 0 to 1");
        }
        return amount.value;
    }

    private Function<StyleInput, Color> sourceColor() {
        if (word("of", ColorSource.class) == ColorSource.STATE) {
            if (settings.stateColors() == null || !(reading() instanceof StatusReading status)) {
                throw error("of", "needs a state and the settings of the group \"stateColors\"");
            }
            StateColors colors = settings.stateColors();
            return input -> colors.of(input, status.level(input));
        }
        BiFunction<StyleInput, Double, Color> colors = levelColors();
        Limits limits = limits();
        NumberReading reading = numberReading();
        return input -> colors.apply(input, limits.fraction(input, reading.value(input)));
    }

    /** What the user typed into a setting for text. */
    Function<StyleInput, String> typedText(String name) {
        TextProperty setting = setting(name, text(name), TextProperty.class);
        return input -> input.get(setting);
    }

    /** The part of a line at each end on which it disappears, or 0. */
    double fadeEnds() {
        double part = has("fadeEnds") ? constant("fadeEnds") : 0;
        if (part < 0 || part >= 0.5) {
            throw error("fadeEnds", "must be from 0 to below 0.5");
        }
        return part;
    }

    /** A constant from 0 to 1. */
    double opacity(String name) {
        double value = constant(name);
        if (value < 0 || value > 1) {
            throw error(name, "must be from 0 to 1");
        }
        return value;
    }

    /** One of the words, or a choice setting that offers nothing else. */
    Function<StyleInput, String> choice(String name, List<String> allowed) {
        String value = text(name);
        if (value.startsWith("$")) {
            ChoiceProperty setting = setting(name, value, ChoiceProperty.class);
            if (!allowed.containsAll(setting.options())) {
                throw error(name, "needs a setting with some of the options " + allowed);
            }
            return input -> input.get(setting);
        }
        if (!allowed.contains(value)) {
            throw error(name, "must be one of " + allowed);
        }
        return input -> value;
    }

    /**
     * When something is shown: true, false, "$flag", {"$choice": "Right"}, {"$number": {"above": 0}},
     * {"$number": {"below": "$other"}}, "anyUnit" while there is a unit, "unitShown" while there is one other than
     * degrees, "unitSet" while the user left a unit, or "labelFilled" while the label has a text. Also
     * {"value": "KNOWN"}, see {@link ValueTest}, {"level": "WARNING"} for the state, {"filled": {"atLeast": 1}} for
     * how full the scale is, and
     * {"not": ...}, {"all": [...]} or {"any": [...]} of other conditions. Always, if the field is left out.
     */
    Predicate<StyleInput> condition(String name) {
        return has(name) ? condition(name, take(name)) : input -> true;
    }

    private Predicate<StyleInput> condition(String name, JsonNode value) {
        if (value.isObject() && value.size() == 1) {
            Map.Entry<String, JsonNode> test = value.properties().iterator().next();
            return test(name, test.getKey(), test.getValue());
        }
        if (value.isTextual() && value.textValue().equals("panelShown")) {
            return panelShown();
        }
        if (value.isTextual() && value.textValue().equals("unitShown")) {
            Reading reading = settings.subject().reading();
            return input -> !reading.unit(input).isEmpty() && !isDegrees(reading.unit(input));
        }
        if (value.isTextual() && value.textValue().equals("anyUnit")) {
            Reading reading = settings.subject().reading();
            return input -> !reading.unit(input).isEmpty();
        }
        if (value.isTextual() && value.textValue().equals("unitSet")) {
            NumberReading reading = numberReading();
            return input -> !input.get(reading.unit()).isEmpty();
        }
        if (value.isTextual() && value.textValue().equals("labelFilled")) {
            Reading reading = settings.subject().reading();
            return input -> !input.get(reading.label()).isEmpty();
        }
        if (value.isTextual()) {
            FlagProperty setting = setting(name, value.textValue(), FlagProperty.class);
            return input -> input.get(setting);
        }
        if (!value.isBoolean()) {
            throw error(name, "must be true, false, a setting or a test");
        }
        boolean always = value.booleanValue();
        return input -> always;
    }

    private Predicate<StyleInput> test(String name, String test, JsonNode wanted) {
        return switch (test) {
            case "not" -> condition(name, wanted).negate();
            case "all" -> conditions(name, wanted).stream().reduce(input -> true, Predicate::and);
            case "any" -> conditions(name, wanted).stream().reduce(input -> false, Predicate::or);
            case "value" -> word(name, text(name, wanted), ValueTest.class).of(settings.subject());
            case "level" -> {
                StatusReading.Level level = word(name, text(name, wanted), StatusReading.Level.class);
                if (!(reading() instanceof StatusReading status)) {
                    throw error(name, "needs a state, which " + settings.subject().kind() + " is not");
                }
                yield input -> status.level(input) == level;
            }
            case "filled" -> read(wanted, place(name), settings, Fields::filledTest);
            default -> {
                if (wanted.isObject()) {
                    yield read(wanted, place(name), settings, limit -> {
                        NumberProperty setting = limit.setting("above", test, NumberProperty.class);
                        if (limit.has("below")) {
                            ToDoubleFunction<StyleInput> below = limit.number("below");
                            return input -> input.get(setting) < below.applyAsDouble(input);
                        }
                        double above = limit.constant("above");
                        return input -> input.get(setting) > above;
                    });
                }
                ChoiceProperty setting = setting(name, test, ChoiceProperty.class);
                String option = text(name, wanted);
                if (!setting.options().contains(option)) {
                    throw error(name, "must be one of " + setting.options());
                }
                yield input -> input.get(setting).equals(option);
            }
        };
    }

    /** How far the value fills the scale: {"above": 0} or {"atLeast": 1}, with the fields of {@link ValueRange}. */
    private Predicate<StyleInput> filledTest() {
        ValueRange range = ValueRange.read(this);
        if (has("above")) {
            double above = opacity("above");
            return input -> range.end(input) > above;
        }
        double least = opacity("atLeast");
        return input -> range.end(input) >= least;
    }

    private List<Predicate<StyleInput>> conditions(String name, JsonNode list) {
        if (!list.isArray()) {
            throw error(name, "must be a list");
        }
        List<Predicate<StyleInput>> result = new ArrayList<>();
        list.forEach(value -> result.add(condition(name, value)));
        return result;
    }

    private <P extends StyleProperty<?>> P setting(String name, String reference, Class<P> type) {
        if (!reference.startsWith("$")) {
            throw error(name, "must be a value or a setting with $ in front, not \"" + reference + "\"");
        }
        StyleProperty<?> setting = settings.get(reference.substring(1));
        if (!type.isInstance(setting)) {
            throw error(name, setting == null ? "there is no setting \"" + reference.substring(1) + "\""
                    : "the setting \"" + setting.key() + "\" has the wrong type");
        }
        return type.cast(setting);
    }

    // ---- What the widget shows

    Reading reading() {
        return settings.subject().reading();
    }

    Subject subject() {
        return settings.subject();
    }

    /** The icon of the subject, or another one from the field "icon". */
    Icon icon() {
        return has("icon") ? word("icon", Icon.class) : settings.subject().icon();
    }

    Subject.Kind kind() {
        return subject().kind();
    }

    boolean hasSetting(String key) {
        return settings.has(key);
    }

    NumberReading numberReading() {
        if (reading() instanceof NumberReading number) {
            return number;
        }
        throw error("needs a single number, which " + settings.subject().kind() + " is not");
    }

    /** Whether the user has the background turned on. */
    Predicate<StyleInput> panelShown() {
        return settings.panel()::shown;
    }

    /** The outline of the background for a widget whose content has this size. */
    Function<StyleInput, Shape> panelShape(ToDoubleFunction<StyleInput> width, ToDoubleFunction<StyleInput> height) {
        Panel panel = settings.panel();
        return input -> panel.shape(input, width.applyAsDouble(input), height.applyAsDouble(input));
    }

    Limits limits() {
        if (settings.limits() == null) {
            throw error("needs the settings of the group \"limits\"");
        }
        return settings.limits();
    }

    /** The colour for a fraction of the scale, from the group "levelColors". */
    BiFunction<StyleInput, Double, Color> levelColors() {
        if (settings.levelColors() == null) {
            throw error("needs the settings of the group \"levelColors\"");
        }
        return settings.levelColors();
    }
}
