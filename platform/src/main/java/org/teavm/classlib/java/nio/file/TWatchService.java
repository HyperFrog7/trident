package org.teavm.classlib.java.nio.file;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

/** Browser classlib mapping for java.nio.file.WatchService. */
public interface TWatchService extends java.io.Closeable, Iterable<java.nio.file.WatchKey> {
    @Override
    void close() throws IOException;

    java.nio.file.WatchKey poll();

    java.nio.file.WatchKey take() throws InterruptedException;

    java.nio.file.WatchKey poll(long timeout, TimeUnit unit) throws InterruptedException;

    @Override
    java.util.Iterator<java.nio.file.WatchKey> iterator();
}
