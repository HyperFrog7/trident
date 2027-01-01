package org.teavm.classlib.java.net;

import java.io.IOException;
import java.net.Proxy;
import java.net.SocketAddress;
import java.net.URI;
import java.util.Collections;
import java.util.List;

/** Browser classlib mapping for java.net.ProxySelector. */
public abstract class TProxySelector {
    public TProxySelector() {
    }

    public static TProxySelector getDefault() {
        return new TProxySelector() {
            @Override public List<Proxy> select(URI uri) { return Collections.singletonList(Proxy.NO_PROXY); }
            @Override public void connectFailed(URI uri, SocketAddress sa, IOException ioe) { }
        };
    }

    public static TProxySelector of(java.net.InetSocketAddress proxyAddress) {
        return new TProxySelector() {
            @Override public List<Proxy> select(URI uri) {
                return Collections.singletonList(new Proxy(Proxy.Type.HTTP, proxyAddress));
            }
            @Override public void connectFailed(URI uri, SocketAddress sa, IOException ioe) { }
        };
    }

    public abstract List<Proxy> select(URI uri);

    public abstract void connectFailed(URI uri, SocketAddress sa, IOException ioe);
}
