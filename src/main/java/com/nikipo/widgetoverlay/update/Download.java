package com.nikipo.widgetoverlay.update;

import javax.net.ssl.HttpsURLConnection;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.URI;
import java.time.Duration;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Loads one small file from a fixed address. It is careful, because the answer comes from outside: only HTTPS, no
 * redirects, and limits for size and time.
 */
public final class Download {

    private static final Duration PAUSE_LIMIT = Duration.ofSeconds(10);
    private static final Duration TOTAL_LIMIT = Duration.ofSeconds(30);

    private static final ReachableSocketFactory SOCKETS = new ReachableSocketFactory(InetAddress::getAllByName);

    private final URI address;
    private final int maxBytes;
    private final Duration pauseLimit;
    private final Duration totalLimit;

    public Download(String address, int maxBytes) {
        this(URI.create(address), maxBytes, PAUSE_LIMIT, TOTAL_LIMIT);
        if (!"https".equals(this.address.getScheme())) {
            throw new IllegalArgumentException("Not an HTTPS address: " + address);
        }
    }

    /**
     * For tests, whose server has no certificate.
     *
     * @param pauseLimit the longest wait for the connection, and for the next part of the answer
     */
    Download(URI address, int maxBytes, Duration pauseLimit, Duration totalLimit) {
        this.address = address;
        this.maxBytes = maxBytes;
        this.pauseLimit = pauseLimit;
        this.totalLimit = totalLimit;
    }

    /** Waits for the whole answer. Must not be used on the JavaFX thread. */
    public byte[] load() throws IOException {
        FutureTask<byte[]> request = new FutureTask<>(this::request);
        // Only a virtual thread can be interrupted while it waits for the network.
        Thread.ofVirtual().name("download").start(request);
        try {
            return request.get(totalLimit.toMillis(), TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            throw new IOException("The answer took too long", e);
        } catch (ExecutionException e) {
            throw new IOException(e.getCause().toString(), e.getCause());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted", e);
        } finally {
            request.cancel(true);
        }
    }

    private byte[] request() throws IOException {
        HttpURLConnection connection = (HttpURLConnection) address.toURL().openConnection();
        if (connection instanceof HttpsURLConnection encrypted) {
            encrypted.setSSLSocketFactory(SOCKETS);
        }
        connection.setInstanceFollowRedirects(false);
        connection.setConnectTimeout((int) pauseLimit.toMillis());
        connection.setReadTimeout((int) pauseLimit.toMillis());
        connection.setUseCaches(false);
        // Without this, Java sends its own version.
        connection.setRequestProperty("User-Agent", "widget-overlay");
        connection.setRequestProperty("Connection", "close");
        try {
            int status = connection.getResponseCode();
            if (status != HttpURLConnection.HTTP_OK) {
                throw new IOException("The server answered with status " + status);
            }
            byte[] content = connection.getInputStream().readNBytes(maxBytes + 1);
            if (content.length > maxBytes) {
                throw new IOException("The answer is larger than " + maxBytes + " bytes");
            }
            return content;
        } finally {
            connection.disconnect();
        }
    }
}
