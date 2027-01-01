package org.teavm.classlib.java.net;
import java.net.InetAddress;
import java.net.InetSocketAddress;

/** Browser classlib mapping for java.net.DatagramPacket. */
public class TDatagramPacket {
    private byte[] data;
    private int offset;
    private int length;
    private InetAddress address;
    private int port;

    public TDatagramPacket(byte[] buf, int length) {
        this(buf, 0, length);
    }

    public TDatagramPacket(byte[] buf, int offset, int length) {
        this.data = buf;
        this.offset = offset;
        this.length = length;
    }

    public TDatagramPacket(byte[] buf, int offset, int length, InetAddress address, int port) {
        this(buf, offset, length);
        this.address = address;
        this.port = port;
    }

    public TDatagramPacket(byte[] buf, int length, InetAddress address, int port) {
        this(buf, 0, length, address, port);
    }

    public TDatagramPacket(byte[] buf, int offset, int length, java.net.SocketAddress address) {
        this(buf, offset, length);
        if (address instanceof InetSocketAddress socketAddress) {
            this.address = socketAddress.getAddress();
            this.port = socketAddress.getPort();
        }
    }

    public TDatagramPacket(byte[] buf, int length, java.net.SocketAddress address) {
        this(buf, 0, length, address);
    }

    public InetAddress getAddress() { return address; }
    public void setAddress(InetAddress address) { this.address = address; }
    public int getPort() { return port; }
    public void setPort(int port) { this.port = port; }
    public byte[] getData() { return data; }
    public int getOffset() { return offset; }
    public int getLength() { return length; }
    public void setData(byte[] data) { this.data = data; this.offset = 0; this.length = data == null ? 0 : data.length; }
    public void setData(byte[] data, int offset, int length) { this.data = data; this.offset = offset; this.length = length; }
    public void setLength(int length) { this.length = length; }
    public java.net.SocketAddress getSocketAddress() {
        return address == null ? null : new InetSocketAddress(address, port);
    }
    public void setSocketAddress(java.net.SocketAddress address) {
        if (address instanceof InetSocketAddress socketAddress) {
            this.address = socketAddress.getAddress();
            this.port = socketAddress.getPort();
        }
    }
}
