package org.teavm.classlib.java.nio.channels;

import java.io.IOException;
import java.net.SocketAddress;
import java.net.SocketOption;
import java.nio.ByteBuffer;
import java.nio.channels.ByteChannel;
import java.nio.channels.GatheringByteChannel;
import java.nio.channels.NetworkChannel;
import java.nio.channels.ScatteringByteChannel;
import java.util.Set;

/** Browser classlib mapping for java.nio.channels.SocketChannel; raw TCP is unavailable. */
public abstract class TSocketChannel extends TSelectableChannel
        implements ByteChannel, GatheringByteChannel, ScatteringByteChannel, NetworkChannel {
    public static TSocketChannel open() throws IOException {
        throw new IOException("Socket channels are not supported in the browser runtime");
    }

    public static TSocketChannel open(SocketAddress remote) throws IOException {
        throw new IOException("Socket channels are not supported in the browser runtime");
    }

    public static TSocketChannel open(java.net.ProtocolFamily family) throws IOException {
        throw new IOException("Socket channels are not supported in the browser runtime");
    }

    public abstract SocketAddress getRemoteAddress() throws IOException;

    @Override
    public abstract SocketAddress getLocalAddress() throws IOException;

    @Override
    public abstract TSocketChannel bind(SocketAddress local) throws IOException;

    @Override
    public abstract <T> TSocketChannel setOption(SocketOption<T> name, T value) throws IOException;

    @Override
    public abstract <T> T getOption(SocketOption<T> name) throws IOException;

    @Override
    public abstract Set<SocketOption<?>> supportedOptions();

    public abstract boolean connect(SocketAddress remote) throws IOException;

    public abstract boolean finishConnect() throws IOException;

    public abstract boolean isConnected();

    public abstract boolean isConnectionPending();

    @Override
    public abstract int read(ByteBuffer dst) throws IOException;

    @Override
    public abstract long read(ByteBuffer[] dsts, int offset, int length) throws IOException;

    @Override
    public final long read(ByteBuffer[] dsts) throws IOException {
        return read(dsts, 0, dsts.length);
    }

    @Override
    public abstract int write(ByteBuffer src) throws IOException;

    @Override
    public abstract long write(ByteBuffer[] srcs, int offset, int length) throws IOException;

    @Override
    public final long write(ByteBuffer[] srcs) throws IOException {
        return write(srcs, 0, srcs.length);
    }

    public abstract TSocketChannel shutdownInput() throws IOException;

    public abstract TSocketChannel shutdownOutput() throws IOException;

    public abstract java.net.Socket socket();

    @Override
    public abstract TSocketChannel configureBlocking(boolean block) throws IOException;

    @Override
    public abstract boolean isBlocking();

    @Override
    public abstract Object blockingLock();

    @Override
    public void close() throws IOException {
    }
}
