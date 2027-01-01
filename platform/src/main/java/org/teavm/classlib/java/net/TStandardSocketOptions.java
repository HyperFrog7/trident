package org.teavm.classlib.java.net;

/** Browser classlib mapping for java.net.StandardSocketOptions. */
public final class TStandardSocketOptions {
    public static final java.net.SocketOption<Boolean> SO_BROADCAST = option("SO_BROADCAST", Boolean.class);
    public static final java.net.SocketOption<Boolean> SO_KEEPALIVE = option("SO_KEEPALIVE", Boolean.class);
    public static final java.net.SocketOption<Integer> SO_SNDBUF = option("SO_SNDBUF", Integer.class);
    public static final java.net.SocketOption<Integer> SO_RCVBUF = option("SO_RCVBUF", Integer.class);
    public static final java.net.SocketOption<Boolean> SO_REUSEADDR = option("SO_REUSEADDR", Boolean.class);
    public static final java.net.SocketOption<Boolean> SO_REUSEPORT = option("SO_REUSEPORT", Boolean.class);
    public static final java.net.SocketOption<Integer> SO_LINGER = option("SO_LINGER", Integer.class);
    public static final java.net.SocketOption<Integer> IP_TOS = option("IP_TOS", Integer.class);
    public static final java.net.SocketOption<java.net.NetworkInterface> IP_MULTICAST_IF =
            option("IP_MULTICAST_IF", java.net.NetworkInterface.class);
    public static final java.net.SocketOption<Integer> IP_MULTICAST_TTL = option("IP_MULTICAST_TTL", Integer.class);
    public static final java.net.SocketOption<Boolean> IP_MULTICAST_LOOP =
            option("IP_MULTICAST_LOOP", Boolean.class);
    public static final java.net.SocketOption<Boolean> TCP_NODELAY = option("TCP_NODELAY", Boolean.class);

    private TStandardSocketOptions() {
    }

    private static <T> java.net.SocketOption<T> option(final String name, final Class<T> type) {
        return new java.net.SocketOption<T>() {
            @Override
            public String name() {
                return name;
            }

            @Override
            public Class<T> type() {
                return type;
            }

            @Override
            public String toString() {
                return name;
            }
        };
    }
}
