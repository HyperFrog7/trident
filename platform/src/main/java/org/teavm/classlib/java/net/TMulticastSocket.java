package org.teavm.classlib.java.net;
import java.net.InetAddress;
import java.net.InetSocketAddress;

import java.io.IOException;

/** Browser classlib mapping for java.net.MulticastSocket; multicast is unavailable. */
public class TMulticastSocket extends TDatagramSocket {
    private InetAddress interfaceAddress;
    private TNetworkInterface networkInterface;
    private int timeToLive = 1;
    private boolean loopbackMode = true;

    public TMulticastSocket() throws IOException {
        super();
    }

    public TMulticastSocket(int port) throws IOException {
        super(port);
    }

    public TMulticastSocket(java.net.SocketAddress bindaddr) throws IOException {
        super(bindaddr);
    }

    public void joinGroup(InetAddress mcastaddr) throws IOException {
        throw new IOException("Multicast is not supported in the browser runtime");
    }

    public void joinGroup(java.net.SocketAddress mcastaddr, TNetworkInterface netIf) throws IOException {
        throw new IOException("Multicast is not supported in the browser runtime");
    }

    public void leaveGroup(InetAddress mcastaddr) throws IOException {
    }

    public void leaveGroup(java.net.SocketAddress mcastaddr, TNetworkInterface netIf) throws IOException {
    }

    public InetAddress getInterface() { return interfaceAddress; }
    public void setInterface(InetAddress inf) { interfaceAddress = inf; }
    public TNetworkInterface getTNetworkInterface() { return networkInterface; }
    public void setTNetworkInterface(TNetworkInterface netIf) { networkInterface = netIf; }
    public int getTimeToLive() { return timeToLive; }
    public void setTimeToLive(int ttl) { timeToLive = ttl; }
    public boolean getLoopbackMode() { return loopbackMode; }
    public void setLoopbackMode(boolean disable) { loopbackMode = disable; }
}
