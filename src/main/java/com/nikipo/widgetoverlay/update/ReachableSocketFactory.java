package com.nikipo.widgetoverlay.update;

import javax.net.ssl.SSLSocketFactory;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketAddress;
import java.util.ArrayList;
import java.util.List;

/**
 * Connects to the first address of a server that answers. GitHub has several, some networks cannot reach all of them,
 * and Java alone tries only one. Encryption and the check of the certificate stay those of Java.
 */
final class ReachableSocketFactory extends SSLSocketFactory {

    private static final int TRY_MILLIS = 2000;

    /** Finds all addresses of a server. */
    interface Lookup {
        InetAddress[] of(String host) throws IOException;
    }

    private final SSLSocketFactory encryption = (SSLSocketFactory) SSLSocketFactory.getDefault();
    private final Lookup lookup;
    /** Tried first, so that only the first of many downloads has to wait. */
    private volatile InetAddress lastReachable;

    ReachableSocketFactory(Lookup lookup) {
        this.lookup = lookup;
    }

    private InetSocketAddress reachable(InetSocketAddress wanted) throws IOException {
        List<InetAddress> addresses = new ArrayList<>(List.of(lookup.of(wanted.getHostString())));
        if (addresses.remove(lastReachable)) {
            addresses.addFirst(lastReachable);
        }
        for (InetAddress address : addresses) {
            InetSocketAddress one = new InetSocketAddress(address, wanted.getPort());
            // A socket cannot be used again after it failed, so each address is tried with one of its own.
            try (Socket attempt = new Socket()) {
                attempt.connect(one, TRY_MILLIS);
                lastReachable = address;
                return one;
            } catch (IOException e) {
                // The next address may work.
            }
        }
        return wanted;
    }

    /** Java connects this socket and then adds the encryption with the method below. */
    @Override
    public Socket createSocket() {
        return new Socket() {
            @Override
            public void connect(SocketAddress address, int timeout) throws IOException {
                super.connect(reachable((InetSocketAddress) address), timeout);
            }
        };
    }

    @Override
    public Socket createSocket(Socket socket, String host, int port, boolean autoClose) throws IOException {
        return encryption.createSocket(socket, host, port, autoClose);
    }

    @Override
    public Socket createSocket(String host, int port) throws IOException {
        return encryption.createSocket(host, port);
    }

    @Override
    public Socket createSocket(String host, int port, InetAddress from, int fromPort) throws IOException {
        return encryption.createSocket(host, port, from, fromPort);
    }

    @Override
    public Socket createSocket(InetAddress host, int port) throws IOException {
        return encryption.createSocket(host, port);
    }

    @Override
    public Socket createSocket(InetAddress host, int port, InetAddress from, int fromPort) throws IOException {
        return encryption.createSocket(host, port, from, fromPort);
    }

    @Override
    public String[] getDefaultCipherSuites() {
        return encryption.getDefaultCipherSuites();
    }

    @Override
    public String[] getSupportedCipherSuites() {
        return encryption.getSupportedCipherSuites();
    }
}
