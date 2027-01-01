package org.teavm.classlib.java.nio.channels;

import java.io.IOException;
import java.net.SocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.ByteChannel;

/** Browser classlib mapping for java.nio.channels.DatagramChannel; UDP is unavailable. */
public abstract class TDatagramChannel implements ByteChannel {
    public static TDatagramChannel open() throws IOException {
        throw new IOException("Datagram channels are not supported in the browser runtime");
    }

    public abstract int read(ByteBuffer dst) throws IOException;

    public abstract long read(ByteBuffer[] dsts, int offset, int length) throws IOException;

    public abstract int write(ByteBuffer src) throws IOException;

    public abstract long write(ByteBuffer[] srcs, int offset, int length) throws IOException;

    public abstract SocketAddress receive(ByteBuffer dst) throws IOException;

    public abstract int send(ByteBuffer src, SocketAddress target) throws IOException;

    public abstract TDatagramChannel bind(SocketAddress local) throws IOException;

    public abstract SocketAddress getLocalAddress() throws IOException;

    public abstract TDatagramChannel connect(SocketAddress remote) throws IOException;

    public abstract TDatagramChannel disconnect() throws IOException;

    public abstract boolean isConnected();

    public abstract TDatagramChannel configureBlocking(boolean block) throws IOException;

    public abstract boolean isBlocking();

    public abstract Object blockingLock();

    public abstract java.net.DatagramSocket socket();

    @Override public void close() throws IOException { }
}
