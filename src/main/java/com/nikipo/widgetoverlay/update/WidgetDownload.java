package com.nikipo.widgetoverlay.update;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nikipo.widgetoverlay.overlay.widget.WidgetStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.URI;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.regex.Pattern;

/** Finds new widgets in the folder "widgets" of the project on GitHub and downloads them. */
public final class WidgetDownload {

    /** A widget in the list that can be downloaded. */
    public record Entry(String id, int version, String sha256) {

        String file() {
            return id + "-" + version + ".json";
        }
    }

    private static final Logger logger = LoggerFactory.getLogger(WidgetDownload.class);
    private static final URI ADDRESS =
            URI.create("https://raw.githubusercontent.com/nikipoatgit/widget-overlay/main/widgets/");
    private static final int LIST_FORMAT = 1;
    private static final int MAX_LIST_BYTES = 256 * 1024;
    static final int MAX_WIDGET_BYTES = 64 * 1024;
    private static final Duration PAUSE_LIMIT = Duration.ofSeconds(10);
    /** For the list, and for all widgets together. */
    private static final Duration TOTAL_LIMIT = Duration.ofSeconds(30);
    /** The id becomes a file name, so nothing else may be in it. */
    private static final Pattern ID = Pattern.compile("[a-z][A-Za-z0-9]{0,63}");
    private static final Pattern SHA_256 = Pattern.compile("[0-9a-f]{64}");

    private final URI address;
    private final WidgetStore store;

    public WidgetDownload(WidgetStore store) {
        this(ADDRESS, store);
    }

    /** For tests, whose server has no certificate. */
    WidgetDownload(URI address, WidgetStore store) {
        this.address = address;
        this.store = store;
    }

    /** The widgets that are not installed, or only in an older version. */
    public List<Entry> findNew() throws IOException {
        JsonNode list = new ObjectMapper().readTree(load("index.json", MAX_LIST_BYTES, TOTAL_LIMIT));
        if (list.path("format").asInt() != LIST_FORMAT) {
            throw new IOException("The list of widgets has an unknown format");
        }
        List<Entry> found = new ArrayList<>();
        for (JsonNode one : list.path("widgets")) {
            Entry entry = new Entry(one.path("id").asText(), one.path("version").asInt(),
                    one.path("sha256").asText());
            if (!ID.matcher(entry.id()).matches() || !SHA_256.matcher(entry.sha256()).matches()
                    || !entry.file().equals(one.path("file").asText())) {
                logger.warn("Skipped a wrong entry in the list of widgets");
            } else if (store.wants(entry.id(), entry.version(), one.path("format").asInt())) {
                found.add(entry);
            }
        }
        return found;
    }

    /** Downloads the widgets and makes them usable. Returns false if any of them failed. */
    public boolean install(List<Entry> entries) {
        long end = System.nanoTime() + TOTAL_LIMIT.toNanos();
        boolean complete = true;
        for (Entry entry : entries) {
            try {
                byte[] content = load(entry.file(), MAX_WIDGET_BYTES, Duration.ofNanos(end - System.nanoTime()));
                if (!sha256(content).equals(entry.sha256())) {
                    throw new IOException("The SHA-256 is not the one in the list");
                }
                store.save(entry.id(), entry.version(), content);
            } catch (IOException | IllegalArgumentException e) {
                logger.warn("Could not download the widget {}: {}", entry.file(), e.getMessage());
                complete = false;
            }
        }
        store.load();
        return complete;
    }

    private byte[] load(String file, int maxBytes, Duration limit) throws IOException {
        if (!limit.isPositive()) {
            throw new IOException("There was no time left");
        }
        return new Download(address.resolve(file), maxBytes, PAUSE_LIMIT, limit).load();
    }

    static String sha256(byte[] content) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e); // Every Java has it.
        }
    }
}
