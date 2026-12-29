package com.nikipo.widgetoverlay.update;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Timeout(20)
class ReachableSocketFactoryTest {

    private static final InetAddress WORKING = InetAddress.getLoopbackAddress();

    @Test
    void triesTheNextAddressWhenOneDoesNotAnswer() throws IOException {
        // Nothing listens at the second loopback address, and some systems do not even have it.
        InetAddress dead = InetAddress.getByName("127.0.0.2");
        ReachableSocketFactory factory =
                new ReachableSocketFactory(host -> new InetAddress[]{dead, WORKING});
        try (ServerSocket server = new ServerSocket(0, 5, WORKING); Socket socket = factory.createSocket()) {
            socket.connect(new InetSocketAddress(dead, server.getLocalPort()), 5000);

            assertEquals(WORKING, socket.getInetAddress());
        }
    }

    @Test
    void failsWhenNoAddressAnswers() throws IOException {
        int port;
        try (ServerSocket closed = new ServerSocket(0, 1, WORKING)) {
            port = closed.getLocalPort();
        }
        ReachableSocketFactory factory = new ReachableSocketFactory(host -> new InetAddress[]{WORKING});
        try (Socket socket = factory.createSocket()) {
            assertThrows(IOException.class, () -> socket.connect(new InetSocketAddress(WORKING, port), 5000));
        }
    }
}
