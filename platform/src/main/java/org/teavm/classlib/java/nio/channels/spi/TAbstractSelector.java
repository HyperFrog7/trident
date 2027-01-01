package org.teavm.classlib.java.nio.channels.spi;

import java.io.IOException;
import java.util.Collections;
import java.util.Set;

/** Browser classlib mapping for java.nio.channels.spi.AbstractSelector. */
public abstract class TAbstractSelector extends org.teavm.classlib.java.nio.channels.TSelector {
    private final TSelectorProvider provider;

    protected TAbstractSelector(TSelectorProvider provider) {
        this.provider = provider;
    }

    @Override
    public TSelectorProvider provider() {
        return provider;
    }

    @Override
    public Set<java.nio.channels.SelectionKey> keys() {
        return Collections.emptySet();
    }

    @Override
    public Set<java.nio.channels.SelectionKey> selectedKeys() {
        return Collections.emptySet();
    }

    @Override
    public int selectNow() throws IOException {
        return 0;
    }

    @Override
    public int select(long timeout) throws IOException {
        return 0;
    }

    @Override
    public int select() throws IOException {
        return 0;
    }

    @Override
    public org.teavm.classlib.java.nio.channels.TSelector wakeup() {
        return this;
    }
}
