package org.teavm.classlib.java.net;
import java.net.InetAddress;
import java.net.InetSocketAddress;

import java.io.IOException;

/** Browser classlib mapping for java.net.DatagramSocket; UDP is unavailable. */
public class TDatagramSocket implements java.io.Closeable {
    private boolean bound;
    private boolean closed;

    public TDatagramSocket() {
    }

    public TDatagramSocket(int port) {
        bound = true;
    }

    public TDatagramSocket(int port, InetAddress laddr) {
        bound = true;
    }

    public TDatagramSocket(java.net.SocketAddress bindaddr) {
        bound = true;
    }

    public void bind(java.net.SocketAddress addr) throws IOException {
        bound = true;
    }

    public void send(TDatagramPacket p) throws IOException {
        throw new IOException("UDP is not supported in the browser runtime");
    }

    public void receive(TDatagramPacket p) throws IOException {
        throw new IOException("UDP is not supported in the browser runtime");
    }

    public void close() {
        closed = true;
        bound = false;
    }

    public boolean isBound() { return bound; }
    public boolean isClosed() { return closed; }
    public InetAddress getLocalAddress() { return InetAddress.getLoopbackAddress(); }
    public java.net.SocketAddress getLocalSocketAddress() { return new InetSocketAddress(0); }
    public java.net.SocketAddress getRemoteSocketAddress() { return null; }
    public boolean getBroadcast() { return false; }
    public void setBroadcast(boolean on) { }
    public int getReceiveBufferSize() { return 8192; }
    public void setReceiveBufferSize(int size) { }
    public int getSendBufferSize() { return 8192; }
    public void setSendBufferSize(int size) { }
    public boolean getReuseAddress() { return true; }
    public void setReuseAddress(boolean on) { }
    public int getSoTimeout() { return 0; }
    public void setSoTimeout(int timeout) { }
    public int getTrafficClass() { return 0; }
    public void setTrafficClass(int tc) { }
}
