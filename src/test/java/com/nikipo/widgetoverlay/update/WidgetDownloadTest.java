package com.nikipo.widgetoverlay.update;

import com.nikipo.widgetoverlay.overlay.widget.WidgetStore;
import com.nikipo.widgetoverlay.update.WidgetDownload.Entry;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Timeout(20)
class WidgetDownloadTest {

    private static final byte[] CONTENT = "a widget".getBytes(UTF_8);
    private static final String SHA = WidgetDownload.sha256(CONTENT);

    private final Map<String, byte[]> files = new HashMap<>();
    private final Store store = new Store();
    private HttpServer server;
    private WidgetDownload download;

    /** Has version 2 of the widget "old". The real one is tested in WidgetLibraryTest. */
    private static final class Store implements WidgetStore {

        private final List<String> saved = new ArrayList<>();
        private int loads;

        @Override
        public void load() {
            loads++;
        }

        @Override
        public boolean wants(String id, int version, int format) {
            return format == 1 && version > (id.equals("old") ? 2 : 0);
        }

        @Override
        public void save(String id, int version, byte[] content) {
            if (id.equals("bad")) {
                throw new IllegalArgumentException("bad.json: is bad");
            }
            saved.add(id + " " + version + " " + new String(content, UTF_8));
        }
    }

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/widgets/", exchange -> {
            byte[] content = files.get(exchange.getRequestURI().getPath().substring("/widgets/".length()));
            exchange.sendResponseHeaders(content == null ? 404 : 200, content == null ? -1 : content.length);
            if (content != null) {
                exchange.getResponseBody().write(content);
            }
            exchange.close();
        });
        server.start();
        download = new WidgetDownload(URI.create("http://" + server.getAddress().getAddress().getHostAddress() + ":"
                + server.getAddress().getPort() + "/widgets/"), store);
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    void findsNewAndNewerWidgetsAndSavesThem() throws IOException {
        list(entry("fresh", 1, "fresh-1.json", 1), entry("old", 3, "old-3.json", 1),
                entry("old", 2, "old-2.json", 1), entry("future", 1, "future-1.json", 2));
        files.put("fresh-1.json", CONTENT);
        files.put("old-3.json", CONTENT);

        List<Entry> found = download.findNew();
        assertEquals(List.of(new Entry("fresh", 1, SHA), new Entry("old", 3, SHA)), found);
        assertEquals(List.of(), store.saved);

        assertTrue(download.install(found));
        assertEquals(List.of("fresh 1 a widget", "old 3 a widget"), store.saved);
        assertEquals(1, store.loads);
    }

    @Test
    void oneFailureDoesNotStopTheOthers() {
        files.put("changed-1.json", "something else".getBytes(UTF_8));
        files.put("large-1.json", new byte[WidgetDownload.MAX_WIDGET_BYTES + 1]);
        files.put("bad-1.json", CONTENT);
        files.put("good-1.json", CONTENT);
        String largeSha = WidgetDownload.sha256(files.get("large-1.json"));

        assertFalse(download.install(List.of(new Entry("changed", 1, SHA), new Entry("large", 1, largeSha),
                new Entry("missing", 1, SHA), new Entry("bad", 1, SHA), new Entry("good", 1, SHA))));

        assertEquals(List.of("good 1 a widget"), store.saved);
    }

    @ParameterizedTest
    @ValueSource(strings = {"../evil", "..", "a/b", "a\\\\b", "/etc", "C:evil", "Evil", "1evil", "a.b", "a b", "",
            "http://example.org/a", "a%2e"})
    void skipsIdsThatCouldLeaveTheFolder(String id) throws IOException {
        list(entry(id, 1, id + "-1.json", 1), entry("fresh", 1, "fresh-1.json", 1));

        assertEquals(List.of(new Entry("fresh", 1, SHA)), download.findNew());
    }

    @Test
    void skipsWrongEntries() throws IOException {
        list(entry("fresh", 1, "../fresh-1.json", 1), entry("fresh", 1, "fresh-2.json", 1),
                entry("a".repeat(65), 1, "a".repeat(65) + "-1.json", 1),
                entry("fresh", 1, "fresh-1.json", 1).replace(SHA, "123"), "{}", "1", "null", "[]");

        assertEquals(List.of(), download.findNew());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "[]", "{\"format\": 2, \"widgets\": []}", "{\"format\": 1, \"widgets\": [", "<html>"})
    void refusesAWrongList(String list) {
        files.put("index.json", list.getBytes(UTF_8));

        assertThrows(IOException.class, download::findNew);
    }

    @Test
    void refusesALargeOrMissingList() {
        assertThrows(IOException.class, download::findNew);
        files.put("index.json", " ".repeat(256 * 1024 + 1).getBytes(UTF_8));
        assertThrows(IOException.class, download::findNew);
    }

    private void list(String... entries) {
        files.put("index.json",
                ("{\"format\": 1, \"widgets\": [" + String.join(",", entries) + "]}").getBytes(UTF_8));
    }

    private static String entry(String id, int version, String file, int format) {
        return """
                {"id": "%s", "name": "Name", "file": "%s", "version": %d, "sha256": "%s", "format": %d,
                 "kinds": ["RANGE"]}""".formatted(id, file, version, SHA, format);
    }
}
