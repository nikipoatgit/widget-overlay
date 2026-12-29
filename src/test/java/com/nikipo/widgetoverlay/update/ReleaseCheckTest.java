package com.nikipo.widgetoverlay.update;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.util.Optional;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ReleaseCheckTest {

    @ParameterizedTest
    @CsvSource({"v1.0.1, 1.0.0, 1.0.1", "1.2.0, 1.1.9, 1.2.0", "v1.10.0, 1.9.0, 1.10.0", "v2.0.0, 1.99.99, 2.0.0"})
    void findsAHigherVersion(String tag, String current, String expected) throws IOException {
        assertEquals(Optional.of(expected), newerVersion("{\"tag_name\": \"" + tag + "\"}", current));
    }

    @ParameterizedTest
    @CsvSource({"v1.0.0, 1.0.0", "v1.9.0, 1.10.0", "v0.9.9, 1.0.0", "v1.99.99, 2.0.0"})
    void ignoresTheSameAndLowerVersions(String tag, String current) throws IOException {
        assertEquals(Optional.empty(), newerVersion("{\"tag_name\": \"" + tag + "\"}", current));
    }

    @ParameterizedTest
    @ValueSource(strings = {"{\"tag_name\": \"\"}", "{\"tag_name\": \"latest\"}", "{\"tag_name\": \"v2.0\"}",
            "{\"tag_name\": \"v2.0.0-beta\"}", "{\"tag_name\": \"v2.0.0\\nmore\"}", "{\"tag_name\": \"v-2.0.0\"}",
            "{\"tag_name\": \"v99999999999.0.0\"}", "{\"tag_name\": null}", "{\"tag_name\": {\"a\": 1}}",
            "{\"message\": \"Not Found\"}", "[]", "null", ""})
    void ignoresAnswersWithoutAReadableVersion(String answer) throws IOException {
        assertEquals(Optional.empty(), newerVersion(answer, "1.0.0"));
    }

    @Test
    void refusesAnAnswerThatIsNotJson() {
        assertThrows(IOException.class, () -> newerVersion("<html>Sign in</html>", "1.0.0"));
    }

    private static Optional<String> newerVersion(String answer, String current) throws IOException {
        return ReleaseCheck.newerVersion(answer.getBytes(UTF_8), current);
    }
}
