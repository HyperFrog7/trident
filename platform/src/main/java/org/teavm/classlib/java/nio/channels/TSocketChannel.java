package org.teavm.classlib.java.nio.channels;

import java.io.IOException;
import java.net.SocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.ByteChannel;

/** Browser classlib mapping for java.nio.channels.SocketChannel; raw TCP is unavailable. */
public abstract class TSocketChannel implements ByteChannel {
    public static TSocketChannel open() throws IOException {
        throw new IOException("Socket channels are not supported in the browser runtime");
    }

    public static TSocketChannel open(SocketAddress remote) throws IOException {
        throw new IOException("Socket channels are not supported in the browser runtime");
    }

    public abstract SocketAddress getRemoteAddress() throws IOException;

    public abstract SocketAddress getLocalAddress() throws IOException;

    public abstract TSocketChannel bind(SocketAddress local) throws IOException;

    public abstract TSocketChannel connect(SocketAddress remote) throws IOException;

    public abstract boolean finishConnect() throws IOException;

    public abstract boolean isConnected();

    public abstract boolean isConnectionPending();

    public abstract int read(ByteBuffer dst) throws IOException;

    public abstract long read(ByteBuffer[] dsts, int offset, int length) throws IOException;

    public final long read(ByteBuffer[] dsts) throws IOException {
        return read(dsts, 0, dsts.length);
    }

    public abstract int write(ByteBuffer src) throws IOException;

    public abstract long write(ByteBuffer[] srcs, int offset, int length) throws IOException;

    public final long write(ByteBuffer[] srcs) throws IOException {
        return write(srcs, 0, srcs.length);
    }

    public abstract TSocketChannel shutdownInput() throws IOException;

    public abstract TSocketChannel shutdownOutput() throws IOException;

    public abstract java.net.Socket socket();

    public abstract TSocketChannel configureBlocking(boolean block) throws IOException;

    public abstract boolean isBlocking();

    public abstract Object blockingLock();

    @Override public void close() throws IOException { }
}
