package com.nikipo.widgetoverlay.overlay.style.json;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.nikipo.widgetoverlay.overlay.style.Icon;
import com.nikipo.widgetoverlay.overlay.style.NumberReading;
import com.nikipo.widgetoverlay.overlay.style.Subject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Damaged files. {@link JsonStyleTest} tests what correct files look like. */
@Timeout(60)
class StyleFileTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final Subject SPEED = new Subject(Subject.Kind.RANGE, new NumberReading("SPEED", "m/s", 1),
            Icon.SPEED, false, 0, 40, 10);

    @ParameterizedTest
    @ValueSource(strings = {"arcSide", "launchRow", "classicCorner"})
    void refusesDamagedFiles(String id) throws IOException {
        String json = builtIn(id);
        assertRefused(id, json.substring(0, json.length() / 2));
        assertRefused(id, json + "x");
        assertRefused(id, "");
        assertRefused(id, "[]");
        for (String field : List.of("format", "version", "id", "name", "kinds", "category", "panel", "content")) {
            ObjectNode missing = tree(json);
            missing.remove(field);
            assertRefused(id, missing.toString());
            ObjectNode wrongType = tree(json);
            wrongType.put(field, true);
            assertRefused(id, wrongType.toString());
        }
        assertRefused(id, tree(json).put("surprise", 1).toString());
        for (String number : List.of("NaN", "Infinity", "1e999", "1e999999999", "1000001", "-1")) {
            assertRefused(id, json.replaceFirst("\"version\": *\\d+", "\"version\": " + number));
        }
    }

    /** Some changes are allowed, but nothing may fail in another way or never end. */
    @ParameterizedTest
    @ValueSource(strings = {"arcSide", "launchRow", "classicCorner"})
    void everyDamagedFieldIsHandled(String id) throws IOException {
        ObjectNode root = tree(builtIn(id));
        List<ObjectNode> objects = new ArrayList<>();
        collect(root, objects);
        for (ObjectNode object : objects) {
            for (Map.Entry<String, JsonNode> field : List.copyOf(object.properties())) {
                object.remove(field.getKey());
                tryOut(id, root);
                for (JsonNode wrong : List.of(MAPPER.nullNode(), MAPPER.getNodeFactory().textNode("x"),
                        MAPPER.createArrayNode(), MAPPER.createObjectNode(),
                        MAPPER.getNodeFactory().numberNode(1_000_000), MAPPER.getNodeFactory().numberNode(-5),
                        MAPPER.getNodeFactory().numberNode(Double.MAX_VALUE))) {
                    object.set(field.getKey(), wrong);
                    tryOut(id, root);
                }
                object.set(field.getKey(), field.getValue());
            }
        }
    }

    @Test
    void refusesFilesThatWouldTakeTooLong() throws IOException {
        String json = builtIn("arcSide");
        assertRefused("arcSide", "{\"content\": " + "[".repeat(30_000));

        ObjectNode deep = tree(json);
        deep.set("content", nested("group", 15));
        assertRefused("arcSide", deep.toString());

        ObjectNode grids = tree(json);
        grids.set("content", nested("grid", 2));
        assertRefused("arcSide", grids.toString());

        ObjectNode many = tree(json);
        ArrayNode parts = MAPPER.createArrayNode();
        for (int i = 0; i < 300; i++) {
            parts.add(MAPPER.createObjectNode().put("part", "space"));
        }
        many.set("content", MAPPER.createObjectNode().put("part", "row").set("content", parts));
        assertRefused("arcSide", many.toString());
    }

    private static JsonNode nested(String part, int levels) {
        JsonNode result = MAPPER.createObjectNode().put("part", "space");
        for (int i = 0; i < levels; i++) {
            result = MAPPER.createObjectNode().put("part", part).set("content", result);
        }
        return result;
    }

    private static void collect(JsonNode node, List<ObjectNode> objects) {
        if (node instanceof ObjectNode object) {
            objects.add(object);
        }
        node.forEach(child -> collect(child, objects));
    }

    private static void tryOut(String id, JsonNode root) throws IOException {
        try {
            StyleFile file = StyleFile.read(id + ".json", root.toString().getBytes(UTF_8));
            if (file.suits(SPEED)) {
                file.tryOut(SPEED, 25.0);
            }
        } catch (IllegalArgumentException e) {
            assertTrue(e.getMessage().startsWith(id + ".json"), e.getMessage());
        }
    }

    private static void assertRefused(String id, String json) {
        IllegalArgumentException mistake = assertThrows(IllegalArgumentException.class,
                () -> StyleFile.read(id + ".json", json.getBytes(UTF_8)).style(SPEED));
        assertTrue(mistake.getMessage().startsWith(id + ".json"), mistake.getMessage());
    }

    private static ObjectNode tree(String json) throws IOException {
        return (ObjectNode) MAPPER.readTree(json);
    }

    private static String builtIn(String id) throws IOException {
        try (var file = StyleFileTest.class.getResourceAsStream("/widgets/" + id + ".json")) {
            return new String(Objects.requireNonNull(file).readAllBytes(), UTF_8);
        }
    }
}
