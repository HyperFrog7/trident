package org.teavm.classlib.java.nio.channels;

import java.io.IOException;
import java.net.SocketAddress;
import java.nio.channels.Channel;

/** Browser classlib mapping for java.nio.channels.ServerSocketChannel; raw TCP is unavailable. */
public abstract class TServerSocketChannel implements Channel {
    public static TServerSocketChannel open() throws IOException {
        throw new IOException("Server socket channels are not supported in the browser runtime");
    }

    public abstract TSocketChannel accept() throws IOException;

    public abstract TServerSocketChannel bind(SocketAddress local, int backlog) throws IOException;

    public abstract SocketAddress getLocalAddress() throws IOException;

    public abstract java.net.ServerSocket socket();

    public abstract TServerSocketChannel configureBlocking(boolean block) throws IOException;

    public abstract boolean isBlocking();

    public abstract Object blockingLock();

    @Override public void close() throws IOException { }
}
