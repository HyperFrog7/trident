package org.teavm.classlib.java.net;
import java.net.InetAddress;
import java.net.InetSocketAddress;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/** Browser classlib mapping for java.net.Socket; raw TCP sockets are unavailable. */
public class TSocket implements java.io.Closeable {
    private boolean connected;
    private boolean closed;
    private String host;
    private int port;
    private final InputStream in = new ByteArrayInputStream(new byte[0]);
    private final OutputStream out = new ByteArrayOutputStream();

    public TSocket() {
    }

    public TSocket(String host, int port) throws IOException {
        this.host = host;
        this.port = port;
    }

    public TSocket(InetAddress address, int port) {
        this.host = address == null ? null : address.getHostName();
        this.port = port;
    }

    public void connect(java.net.SocketAddress endpoint) throws IOException {
        connect(endpoint, 0);
    }

    public void connect(java.net.SocketAddress endpoint, int timeout) throws IOException {
        if (endpoint instanceof InetSocketAddress address) {
            this.host = address.getHostString();
            this.port = address.getPort();
            this.connected = true;
            return;
        }
        throw new IOException("Unsupported socket address");
    }

    public void bind(java.net.SocketAddress bindpoint) throws IOException {
    }

    public InputStream getInputStream() throws IOException {
        return in;
    }

    public OutputStream getOutputStream() throws IOException {
        return out;
    }

    public InetAddress getInetAddress() {
        return null;
    }

    public int getPort() {
        return port;
    }

    public java.net.SocketAddress getRemoteSocketAddress() {
        return connected ? new InetSocketAddress(host, port) : null;
    }

    public java.net.SocketAddress getLocalSocketAddress() {
        return new InetSocketAddress(0);
    }

    public boolean isConnected() { return connected; }
    public boolean isClosed() { return closed; }
    public boolean isInputShutdown() { return closed; }
    public boolean isOutputShutdown() { return closed; }
    public boolean getTcpNoDelay() { return true; }
    public void setTcpNoDelay(boolean on) { }
    public boolean getKeepAlive() { return false; }
    public void setKeepAlive(boolean on) { }
    public int getSoLinger() { return -1; }
    public void setSoLinger(boolean on, int linger) { }
    public int getSoTimeout() { return 0; }
    public void setSoTimeout(int timeout) { }
    public int getReceiveBufferSize() { return 8192; }
    public void setReceiveBufferSize(int size) { }
    public int getSendBufferSize() { return 8192; }
    public void setSendBufferSize(int size) { }
    public int getTrafficClass() { return 0; }
    public void setTrafficClass(int tc) { }
    public boolean getReuseAddress() { return true; }
    public void setReuseAddress(boolean on) { }
    public void setPerformancePreferences(int connectionTime, int latency, int bandwidth) { }
    public void shutdownInput() { }
    public void shutdownOutput() { }

    public void close() throws IOException {
        closed = true;
        connected = false;
    }
}
