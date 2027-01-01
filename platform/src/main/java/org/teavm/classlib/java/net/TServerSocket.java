package org.teavm.classlib.java.net;
import java.net.InetAddress;
import java.net.InetSocketAddress;

import java.io.IOException;

/** Browser classlib mapping for java.net.ServerSocket; listening sockets are unavailable. */
public class TServerSocket implements java.io.Closeable {
    private boolean bound;
    private boolean closed;
    private int localPort;

    public TServerSocket() {
    }

    public TServerSocket(int port) throws IOException {
        this(port, 50, null);
    }

    public TServerSocket(int port, int backlog, InetAddress bindAddr) throws IOException {
        if (port < 0 || port > 65535) {
            throw new IllegalArgumentException("port out of range:" + port);
        }
        this.localPort = port;
        this.bound = true;
    }

    public void bind(java.net.SocketAddress endpoint, int backlog) throws IOException {
        bound = true;
        if (endpoint instanceof InetSocketAddress address) {
            localPort = address.getPort();
        }
    }

    public TSocket accept() throws IOException {
        throw new IOException("Server sockets are not supported in the browser runtime");
    }

    public void close() throws IOException {
        closed = true;
        bound = false;
    }

    public boolean isBound() { return bound; }
    public boolean isClosed() { return closed; }
    public int getLocalPort() { return localPort; }
    public java.net.SocketAddress getLocalSocketAddress() { return new InetSocketAddress(localPort); }
    public int getReceiveBufferSize() { return 8192; }
    public void setReceiveBufferSize(int size) { }
    public boolean getReuseAddress() { return true; }
    public void setReuseAddress(boolean on) { }
    public int getSoTimeout() { return 0; }
    public void setSoTimeout(int timeout) { }
    public void setPerformancePreferences(int connectionTime, int latency, int bandwidth) { }
}
