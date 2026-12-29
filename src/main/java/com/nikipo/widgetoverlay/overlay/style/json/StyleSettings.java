package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.style.AttitudeReading;
import com.nikipo.widgetoverlay.overlay.style.AttitudeDrawing;
import com.nikipo.widgetoverlay.overlay.style.LevelColors;
import com.nikipo.widgetoverlay.overlay.style.Limits;
import com.nikipo.widgetoverlay.overlay.style.NumberReading;
import com.nikipo.widgetoverlay.overlay.style.Panel;
import com.nikipo.widgetoverlay.overlay.style.StateColors;
import com.nikipo.widgetoverlay.overlay.style.Subject;
import com.nikipo.widgetoverlay.overlay.widget.Section;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;
import com.nikipo.widgetoverlay.overlay.widget.StyleProperty;
import com.nikipo.widgetoverlay.overlay.widget.StyleProperty.ChoiceProperty;
import com.nikipo.widgetoverlay.overlay.widget.StyleProperty.ColorProperty;
import com.nikipo.widgetoverlay.overlay.widget.StyleProperty.FlagProperty;
import com.nikipo.widgetoverlay.overlay.widget.StyleProperty.NumberProperty;
import com.nikipo.widgetoverlay.overlay.widget.StyleProperty.TextProperty;

import java.awt.Color;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;

/** What a widget file offers to the user for one subject, in the order of the file. */
final class StyleSettings {

    private final Subject subject;
    private final Map<String, StyleProperty<?>> byKey = new LinkedHashMap<>();
    private Limits limits;
    private LevelColors levelColors;
    private StateColors stateColors;
    private Panel panel;

    StyleSettings(Subject subject) {
        this.subject = subject;
    }

    Subject subject() {
        return subject;
    }

    List<StyleProperty<?>> properties() {
        return List.copyOf(byKey.values());
    }

    boolean has(String key) {
        return byKey.containsKey(key);
    }

    /** The setting with this key, or null. */
    StyleProperty<?> get(String key) {
        return byKey.get(key);
    }

    /** Null if the file does not list this group of settings. */
    Limits limits() {
        return limits;
    }

    /** The colour for a fraction of the scale. Null if the file does not list this group of settings. */
    BiFunction<StyleInput, Double, Color> levelColors() {
        return levelColors == null ? null : levelColors::of;
    }

    /** The background as the user sets it up. */
    Panel panel() {
        return panel;
    }

    void setPanel(Panel panel) {
        this.panel = panel;
    }

    /** Null if the file does not list this group of settings. */
    StateColors stateColors() {
        return stateColors;
    }

    /** Adds one entry of the list: a single setting, or a group that several styles share. */
    boolean add(Fields entry) {
        for (StyleProperty<?> property : entry.has("group") ? group(entry) : List.of(single(entry))) {
            if (byKey.put(property.key(), property) != null) {
                throw entry.error("there is already a setting \"" + property.key() + "\"");
            }
        }
        return true;
    }

    private List<StyleProperty<?>> group(Fields entry) {
        String group = entry.text("group");
        return switch (group) {
            case "reading" -> without(entry, subject.reading().properties());
            case "attitude" -> {
                needAttitude(entry);
                List<StyleProperty<?>> all = new ArrayList<>(List.of(AttitudeDrawing.LINE_WIDTH,
                        AttitudeDrawing.PITCH_RANGE, AttitudeDrawing.PITCH_STEP, AttitudeDrawing.PITCH_NUMBERS,
                        AttitudeDrawing.ROLL_SCALE));
                all.addAll(AttitudeReading.adjustments());
                yield all;
            }
            case "attitudeAdjustments" -> {
                needAttitude(entry);
                yield AttitudeReading.adjustments();
            }
            case "limits" -> {
                if (!subject.kind().hasScale()) {
                    throw entry.error("group", subject.kind() + " has no limits");
                }
                limits = new Limits(subject);
                yield limits.properties();
            }
            case "levelColors" -> {
                levelColors = new LevelColors(entry.hexColor("good"), entry.hexColor("warning"),
                        entry.hexColor("bad"));
                yield levelColors.properties();
            }
            case "stateColors" -> {
                stateColors = new StateColors(entry.hexColor("neutral"), entry.hexColor("automatic"),
                        entry.hexColor("good"), entry.hexColor("warning"), entry.hexColor("bad"));
                yield stateColors.properties();
            }
            case "glass" -> Glass.SETTINGS;
            default -> throw entry.error("group", "there is no group \"" + group + "\"");
        };
    }

    private void needAttitude(Fields entry) {
        if (subject.kind() != Subject.Kind.ATTITUDE) {
            throw entry.error("group", subject.kind() + " has no roll and pitch");
        }
    }

    /** Leaves out the settings with the keys in "without", such as the label of a widget that shows none. */
    private static List<StyleProperty<?>> without(Fields entry, List<StyleProperty<?>> all) {
        if (!entry.has("without")) {
            return all;
        }
        List<String> keys = entry.texts("without");
        List<StyleProperty<?>> rest = all.stream().filter(one -> !keys.contains(one.key())).toList();
        if (rest.size() != all.size() - keys.size()) {
            throw entry.error("without", "must be settings of the group");
        }
        return rest;
    }

    private StyleProperty<?> single(Fields entry) {
        String key = entry.text("key");
        String label = entry.text("label");
        Section section = entry.word("section", Section.class);
        String type = entry.text("type");
        return switch (type) {
            case "number" -> usable(entry, new NumberProperty(key, label, entry.subjectNumber("default"),
                    entry.constant("min"), entry.constant("max"), entry.constant("step"), section, unit(entry)));
            case "color" -> usable(entry, new ColorProperty(key, label, entry.text("default"), section));
            case "flag" -> usable(entry, new FlagProperty(key, label, entry.flag("default"), section));
            case "text" -> usable(entry, new TextProperty(key, label, entry.text("default"), section));
            case "choice" -> usable(entry, new ChoiceProperty(key, label, entry.text("default"),
                    entry.has("options") ? entry.texts("options") : Fields.FONTS, section));
            default -> throw entry.error("type", "there is no type \"" + type + "\"");
        };
    }

    /** Defaults on a scale follow the unit system together with the unit of the value. */
    private String unit(Fields entry) {
        return entry.has("followsUnit") && entry.flag("followsUnit")
                && subject.reading() instanceof NumberReading number
                        ? number.usualUnit() : "";
    }

    private static <T> StyleProperty<T> usable(Fields entry, StyleProperty<T> property) {
        if (!property.read(property.defaultValue()).equals(property.defaultValue())) {
            throw entry.error("default", "is not allowed by the setting itself: " + property.defaultValue());
        }
        return property;
    }
}
