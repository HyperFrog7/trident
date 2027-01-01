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

/** Browser classlib mapping for java.nio.channels.DatagramChannel; UDP is unavailable. */
public abstract class TDatagramChannel extends TSelectableChannel
        implements ByteChannel, GatheringByteChannel, ScatteringByteChannel, NetworkChannel {
    public static TDatagramChannel open() throws IOException {
        throw new IOException("Datagram channels are not supported in the browser runtime");
    }

    public static TDatagramChannel open(java.net.ProtocolFamily family) throws IOException {
        throw new IOException("Datagram channels are not supported in the browser runtime");
    }

    @Override
    public abstract int read(ByteBuffer dst) throws IOException;

    @Override
    public abstract long read(ByteBuffer[] dsts, int offset, int length) throws IOException;

    @Override
    public abstract int write(ByteBuffer src) throws IOException;

    @Override
    public abstract long write(ByteBuffer[] srcs, int offset, int length) throws IOException;

    public abstract SocketAddress receive(ByteBuffer dst) throws IOException;

    public abstract int send(ByteBuffer src, SocketAddress target) throws IOException;

    @Override
    public abstract TDatagramChannel bind(SocketAddress local) throws IOException;

    @Override
    public abstract SocketAddress getLocalAddress() throws IOException;

    @Override
    public abstract <T> TDatagramChannel setOption(SocketOption<T> name, T value) throws IOException;

    @Override
    public abstract <T> T getOption(SocketOption<T> name) throws IOException;

    @Override
    public abstract Set<SocketOption<?>> supportedOptions();

    public abstract TDatagramChannel connect(SocketAddress remote) throws IOException;

    public abstract TDatagramChannel disconnect() throws IOException;

    public abstract boolean isConnected();

    @Override
    public abstract TDatagramChannel configureBlocking(boolean block) throws IOException;

    @Override
    public abstract boolean isBlocking();

    @Override
    public abstract Object blockingLock();

    public abstract java.net.DatagramSocket socket();

    @Override
    public void close() throws IOException {
    }
}
