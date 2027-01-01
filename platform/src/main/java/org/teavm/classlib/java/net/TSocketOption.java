package org.teavm.classlib.java.net;

/** Browser classlib mapping for java.net.SocketOption. */
public interface TSocketOption<T> {
    String name();

    Class<T> type();
}
