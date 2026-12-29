package com.nikipo.widgetoverlay.overlay.style.json;

import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.StreamReadConstraints;
import com.fasterxml.jackson.core.StreamReadFeature;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.nikipo.widgetoverlay.overlay.style.BaseStyle;
import com.nikipo.widgetoverlay.overlay.style.Panel;
import com.nikipo.widgetoverlay.overlay.style.PanelLook;
import com.nikipo.widgetoverlay.overlay.style.Subject;
import com.nikipo.widgetoverlay.overlay.widget.StyleCategory;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;
import com.nikipo.widgetoverlay.overlay.model.UnitSystem;
import com.nikipo.widgetoverlay.overlay.widget.WidgetRenderer;
import com.nikipo.widgetoverlay.overlay.widget.WidgetStyle;

import java.awt.Color;
import java.io.IOException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.function.ToDoubleFunction;

/**
 * A widget file: the description of one style as data. {@link #style} turns it into objects that draw, so
 * nothing of the file is looked up while drawing. Every mistake is an {@link IllegalArgumentException} that
 * names the file and the field.
 */
public final class StyleFile {

    /**
     * The newest format that this app reads. Raise it when files can say something that older apps do not know, and
     * write the new number only in files that need it. Files with a lower one stay valid.
     */
    public static final int FORMAT = 1;
    /** Files come from the internet. These limits are far above what a widget needs, but no file can block the app. */
    private static final int MOST_LEVELS = 40;
    private static final int MOST_PARTS = 200;
    private static final int MOST_PARTS_INSIDE = 12;
    private static final JsonMapper MAPPER = JsonMapper.builder(JsonFactory.builder()
            .streamReadConstraints(StreamReadConstraints.builder().maxNestingDepth(MOST_LEVELS).build()).build())
            .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS).build();

    private final String name;
    private final JsonNode content;
    private final List<Subject.Kind> kinds;
    private final int version;

    private StyleFile(String name, JsonNode content) {
        this.name = name;
        this.content = content;
        Fields file = new Fields(content, name + ": ", null);
        if (!reads(file.constant("format"))) {
            throw file.error("format",
                    "must be from 1 to " + FORMAT + ". A newer file needs a newer version of the app");
        }
        if (!name.equals(file.text("id") + ".json")) {
            throw file.error("id", "must be the name of the file");
        }
        this.kinds = file.words("kinds", Subject.Kind.class);
        if (kinds.isEmpty()) {
            throw file.error("kinds", "must not be empty");
        }
        if (content.findValues("part").size() > MOST_PARTS) {
            throw file.error("has more than " + MOST_PARTS + " parts");
        }
        checkParts(content, 0, false);
        double number = file.constant("version");
        if (number < 1 || number > 1_000_000 || number != Math.rint(number)) {
            throw file.error("version", "must be a whole number from 1");
        }
        this.version = (int) number;
    }

    /** Parts measure what is in them, and a grid repeats it, so the work grows very fast with every level. */
    private void checkParts(JsonNode node, int parts, boolean inGrid) {
        boolean grid = "grid".equals(node.path("part").asText());
        int inside = node.has("part") ? parts + 1 : parts;
        if (inside > MOST_PARTS_INSIDE || grid && inGrid) {
            throw new IllegalArgumentException(name + ": too many parts inside each other");
        }
        node.forEach(child -> checkParts(child, inside, inGrid || grid));
    }

    public static StyleFile read(String name, byte[] json) throws IOException {
        try {
            return new StyleFile(name, MAPPER.readTree(json));
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException(name + ": " + e.getMessage(), e);
        }
    }

    public static boolean reads(double format) {
        return format >= 1 && format <= FORMAT && format == Math.rint(format);
    }

    /** Rises with every change of a published file. */
    public int version() {
        return version;
    }

    public boolean suits(Subject subject) {
        return kinds.contains(subject.kind());
    }

    public WidgetStyle style(Subject subject) {
        return named(() -> build(subject));
    }

    /** Draws the style with a value and without one, to find mistakes that only show then. */
    public void tryOut(Subject subject, Object value) {
        WidgetStyle style = style(subject);
        for (Object shown : Arrays.asList(value, null)) {
            named(() -> WidgetRenderer.render(style, new StyleInput(shown, Map.of(), UnitSystem.METRIC), 640,
                    360));
        }
    }

    /** Whatever goes wrong with a file, the message names it. */
    private <T> T named(Supplier<T> work) {
        try {
            return work.get();
        } catch (RuntimeException e) {
            if (e instanceof IllegalArgumentException && String.valueOf(e.getMessage()).startsWith(name)) {
                throw e;
            }
            throw new IllegalArgumentException(name + ": " + e, e);
        }
    }

    private WidgetStyle build(Subject subject) {
        StyleSettings settings = new StyleSettings(subject);
        return Fields.read(content, name + ": ", settings, file -> {
            file.used("format", "kinds", "version");
            file.list("settings", settings::add);
            String id = file.text("id");
            PanelLook look = file.object("panel", StyleFile::panel);
            settings.setPanel(new Panel(BaseStyle.key(id, ""), look));
            // Room at the bottom of the widget that the background leaves free.
            double below = file.has("belowPanel") ? file.constant("belowPanel") : 0;
            // Degrees by which the background leans to the right.
            ToDoubleFunction<StyleInput> slant = file.numberOr("panelSlant", 0);
            // A background in the shape of a part of a ring.
            ArcBand arc = file.has("panelArc") ? file.object("panelArc", ArcBand::read) : null;
            boolean flips = !file.has("flip") || file.flag("flip");
            PanelOutline outline = file.has("outline") ? file.object("outline", PanelOutline::read) : null;
            return new JsonStyle(file.word("category", StyleCategory.class), id, file.text("name"), look, tint(file),
                    below,
                    slant, arc, flips, outline, settings.properties(), conditions(file, settings),
                    file.object("content", Parts::read));
        });
    }

    /** A colour on top of the background, which may follow the state or level. Null if there is none. */
    private static Function<StyleInput, Color> tint(Fields file) {
        return file.has("panelTint") ? file.color("panelTint") : null;
    }

    private static PanelLook panel(Fields panel) {
        PanelLook look = new PanelLook(panel.flag("shown"), panel.hexColor("color"), panel.flag("round"),
                panel.constant("corners"), panel.constant("padding"), 0, PanelLook.none().borderColor());
        return panel.has("border") ? panel.object("border",
                border -> look.withBorder(border.constant("width"), border.hexColor("color"))) : look;
    }

    /** When the settings change anything, by key. */
    private static Map<String, Predicate<StyleInput>> conditions(Fields file, StyleSettings settings) {
        Map<String, Predicate<StyleInput>> conditions = new HashMap<>();
        file.list("applies", rule -> {
            Predicate<StyleInput> when = rule.condition("when");
            for (String key : rule.texts("settings")) {
                if (!settings.has(key)) {
                    throw rule.error("settings", "there is no setting \"" + key + "\"");
                }
                conditions.merge(key, when, Predicate::and);
            }
            return when;
        });
        return conditions;
    }
}
