package org.teavm.classlib.java.nio.channels;

import java.io.IOException;
import java.nio.channels.ClosedChannelException;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.nio.channels.spi.SelectorProvider;

/** Browser classlib mapping for java.nio.channels.SelectableChannel. */
public abstract class TSelectableChannel implements java.nio.channels.Channel {
    protected TSelectableChannel() {
    }

    public abstract SelectorProvider provider();

    public abstract int validOps();

    public abstract boolean isRegistered();

    public abstract SelectionKey keyFor(Selector selector);

    public abstract SelectionKey register(Selector selector, int ops, Object attachment)
            throws ClosedChannelException;

    public final SelectionKey register(Selector selector, int ops) throws ClosedChannelException {
        return register(selector, ops, null);
    }

    public abstract TSelectableChannel configureBlocking(boolean block) throws IOException;

    public abstract boolean isBlocking();

    public abstract Object blockingLock();

    @Override
    public abstract boolean isOpen();

    @Override
    public abstract void close() throws IOException;
}
