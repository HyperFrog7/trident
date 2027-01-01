package org.teavm.classlib.java.nio.file;

/** Browser classlib mapping for java.nio.file.WatchKey. */
public interface TWatchKey {
    boolean isValid();
    void cancel();
    java.nio.file.Watchable watchable();
    java.util.List<java.nio.file.WatchEvent<?>> pollEvents();
    boolean reset();
}
