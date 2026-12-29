package com.nikipo.widgetoverlay.update;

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
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URI;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static java.nio.charset.StandardCharsets.US_ASCII;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Timeout(10)
class DownloadTest {

    private static final int MAX_BYTES = 1000;
    private static final Duration LONG = Duration.ofSeconds(8);
    private static final Duration SHORT = Duration.ofMillis(200);

    private HttpServer server;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    void loadsAnAnswerOfTheLargestAllowedSize() throws IOException {
        answer(200, MAX_BYTES);

        assertArrayEquals(new byte[MAX_BYTES], download(server.getAddress().getPort()).load());
    }

    @Test
    void sendsNothingAboutTheUser() throws IOException {
        AtomicReference<String> userAgent = new AtomicReference<>();
        server.createContext("/", exchange -> {
            userAgent.set(exchange.getRequestHeaders().getFirst("User-Agent"));
            exchange.sendResponseHeaders(200, -1);
            exchange.close();
        });

        download(server.getAddress().getPort()).load();

        assertEquals("widget-overlay", userAgent.get());
    }

    @Test
    void refusesALargerAnswer() {
        answer(200, MAX_BYTES + 1);

        assertFails("larger than", download(server.getAddress().getPort()));
    }

    @Test
    void refusesALargerAnswerThatDoesNotTellItsSize() {
        server.createContext("/", exchange -> {
            exchange.sendResponseHeaders(200, 0);
            exchange.getResponseBody().write(new byte[MAX_BYTES + 1]);
            exchange.close();
        });

        assertFails("larger than", download(server.getAddress().getPort()));
    }

    @Test
    void doesNotFollowRedirects() {
        AtomicBoolean followed = new AtomicBoolean();
        server.createContext("/", exchange -> {
            exchange.getResponseHeaders().set("Location", "/other");
            exchange.sendResponseHeaders(302, -1);
            exchange.close();
        });
        server.createContext("/other", exchange -> {
            followed.set(true);
            exchange.sendResponseHeaders(200, -1);
            exchange.close();
        });

        assertFails("status 302", download(server.getAddress().getPort()));
        assertFalse(followed.get());
    }

    @ParameterizedTest
    @ValueSource(ints = {201, 403, 404, 500})
    void refusesEveryOtherStatus(int status) {
        answer(status, 10);

        assertFails("status " + status, download(server.getAddress().getPort()));
    }

    @Test
    void failsWithoutAServer() {
        int port = server.getAddress().getPort();
        server.stop(0);

        assertFails("ConnectException", download(port));
    }

    @Test
    void failsWhenTheServerIsSilent() throws IOException {
        // Accepts connections, but never answers.
        try (ServerSocket silent = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
            assertFails("SocketTimeoutException", new Download(address(silent.getLocalPort()), MAX_BYTES, SHORT, LONG));
        }
    }

    /** Each part arrives in time, but the whole answer never ends. */
    @ParameterizedTest
    @ValueSource(strings = {"HTTP/1.1 200 OK\r\nX-Endless: ", "HTTP/1.1 200 OK\r\n\r\n"})
    void failsAndDisconnectsWhenTheAnswerTakesTooLong(String start) throws Exception {
        try (ServerSocket slow = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
            CompletableFuture<Boolean> disconnected = CompletableFuture.supplyAsync(() -> sendSlowly(slow, start));

            assertFails("too long", new Download(address(slow.getLocalPort()), Integer.MAX_VALUE - 1, LONG, SHORT));

            assertTrue(disconnected.get(5, TimeUnit.SECONDS));
        }
    }

    @Test
    void acceptsOnlyHttps() {
        assertThrows(IllegalArgumentException.class, () -> new Download("http://localhost/", MAX_BYTES));
    }

    /** @return true when the other side has closed the connection */
    private static boolean sendSlowly(ServerSocket server, String start) {
        try (Socket socket = server.accept()) {
            socket.getOutputStream().write(start.getBytes(US_ASCII));
            for (int i = 0; i < 400; i++) {
                socket.getOutputStream().write('x');
                Thread.sleep(10);
            }
            return false;
        } catch (IOException e) {
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    private void answer(int status, int size) {
        server.createContext("/", exchange -> {
            exchange.sendResponseHeaders(status, size);
            exchange.getResponseBody().write(new byte[size]);
            exchange.close();
        });
    }

    private static void assertFails(String reason, Download download) {
        String message = assertThrows(IOException.class, download::load).getMessage();
        assertTrue(message.contains(reason), message);
    }

    private static Download download(int port) {
        return new Download(address(port), MAX_BYTES, LONG, LONG);
    }

    private static URI address(int port) {
        return URI.create("http://" + InetAddress.getLoopbackAddress().getHostAddress() + ":" + port + "/");
    }
}
