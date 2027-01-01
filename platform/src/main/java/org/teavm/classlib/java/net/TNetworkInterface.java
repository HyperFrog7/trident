package org.teavm.classlib.java.net;
import java.net.InetAddress;
import java.net.InetSocketAddress;

import java.net.SocketException;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.ArrayList;

/** Browser classlib mapping for java.net.NetworkInterface. */
public final class TNetworkInterface {
    private final String name;
    private final int index;

    private TNetworkInterface(String name) {
        this.name = name;
        this.index = Math.abs(name.hashCode());
    }

    public static TNetworkInterface getByName(String name) throws SocketException {
        return name == null ? null : new TNetworkInterface(name);
    }

    public static TNetworkInterface getByIndex(int index) throws SocketException {
        return null;
    }

    public static TNetworkInterface getByInetAddress(InetAddress addr) throws SocketException {
        return null;
    }

    public static Enumeration<TNetworkInterface> getNetworkInterfaces() throws SocketException {
        return Collections.enumeration(Collections.emptyList());
    }

    public String getName() { return name; }
    public String getDisplayName() { return name; }
    public int getIndex() { return index; }
    public byte[] getHardwareAddress() { return new byte[6]; }
    public int getMTU() { return 1500; }
    public boolean isLoopback() { return false; }
    public boolean isVirtual() { return false; }
    public boolean isUp() { return true; }
    public boolean isPointToPoint() { return false; }
    public boolean supportsMulticast() { return false; }
    public Enumeration<InetAddress> getInetAddresses() {
        return Collections.enumeration(Collections.emptyList());
    }
    public java.util.stream.Stream<InetAddress> inetAddresses() {
        return java.util.stream.Stream.empty();
    }
    public List<java.net.InterfaceAddress> getInterfaceAddresses() { return Collections.emptyList(); }
    public List<TNetworkInterface> getSubInterfaces() { return Collections.emptyList(); }
    public TNetworkInterface getParent() { return null; }
    @Override public int hashCode() { return index; }
    @Override public boolean equals(Object obj) {
        return obj instanceof TNetworkInterface other && other.index == index;
    }
    @Override public String toString() { return name; }
}
