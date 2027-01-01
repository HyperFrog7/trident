package org.teavm.classlib.java.nio.channels;

import java.io.IOException;
import java.util.Collections;
import java.util.Set;
import org.teavm.classlib.java.nio.channels.spi.TSelectorProvider;

/** Browser classlib mapping for java.nio.channels.Selector; non-blocking selectors are unavailable. */
public abstract class TSelector implements java.io.Closeable {
    private boolean open = true;

    protected TSelector() {
    }

    public static TSelector open() throws IOException {
        throw new IOException("Selectors are not supported in the browser runtime");
    }

    public abstract TSelectorProvider provider();

    public abstract Set<java.nio.channels.SelectionKey> keys();

    public abstract Set<java.nio.channels.SelectionKey> selectedKeys();

    public abstract int selectNow() throws IOException;

    public abstract int select(long timeout) throws IOException;

    public abstract int select() throws IOException;

    public abstract TSelector wakeup();

    @Override
    public void close() throws IOException {
        open = false;
    }

    public boolean isOpen() {
        return open;
    }
}
