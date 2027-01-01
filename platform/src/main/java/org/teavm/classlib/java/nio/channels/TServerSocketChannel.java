package org.teavm.classlib.java.nio.channels;

import java.io.IOException;
import java.net.SocketAddress;
import java.net.SocketOption;
import java.nio.channels.NetworkChannel;
import java.util.Set;

/** Browser classlib mapping for java.nio.channels.ServerSocketChannel; raw TCP is unavailable. */
public abstract class TServerSocketChannel extends TSelectableChannel implements NetworkChannel {
    public static TServerSocketChannel open() throws IOException {
        throw new IOException("Server socket channels are not supported in the browser runtime");
    }

    public static TServerSocketChannel open(java.net.ProtocolFamily family) throws IOException {
        throw new IOException("Server socket channels are not supported in the browser runtime");
    }

    public abstract TSocketChannel accept() throws IOException;

    public abstract TServerSocketChannel bind(SocketAddress local, int backlog) throws IOException;

    @Override
    public abstract TServerSocketChannel bind(SocketAddress local) throws IOException;

    @Override
    public abstract SocketAddress getLocalAddress() throws IOException;

    @Override
    public abstract <T> TServerSocketChannel setOption(SocketOption<T> name, T value) throws IOException;

    @Override
    public abstract <T> T getOption(SocketOption<T> name) throws IOException;

    @Override
    public abstract Set<SocketOption<?>> supportedOptions();

    public abstract java.net.ServerSocket socket();

    @Override
    public abstract TServerSocketChannel configureBlocking(boolean block) throws IOException;

    @Override
    public abstract boolean isBlocking();

    @Override
    public abstract Object blockingLock();

    @Override
    public void close() throws IOException {
    }
}
