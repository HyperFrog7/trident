package org.teavm.classlib.java.lang;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.concurrent.TimeUnit;

/** Browser classlib mapping for java.lang.Process; child processes are unavailable. */
public abstract class TProcess {
    protected TProcess() {
    }

    public abstract OutputStream getOutputStream();

    public abstract InputStream getInputStream();

    public abstract InputStream getErrorStream();

    public abstract int waitFor() throws InterruptedException;

    public boolean waitFor(long timeout, TimeUnit unit) throws InterruptedException {
        return true;
    }

    public abstract int exitValue();

    public abstract void destroy();

    public TProcess destroyForcibly() {
        destroy();
        return this;
    }

    public boolean isAlive() {
        return false;
    }

    public long pid() {
        return 0L;
    }

    static TProcess unsupported() {
        return new TProcess() {
            private final OutputStream out = new ByteArrayOutputStream();
            private final InputStream in = new ByteArrayInputStream(new byte[0]);
            private final InputStream err = new ByteArrayInputStream(new byte[0]);

            @Override public OutputStream getOutputStream() { return out; }
            @Override public InputStream getInputStream() { return in; }
            @Override public InputStream getErrorStream() { return err; }
            @Override public int waitFor() { return 1; }
            @Override public int exitValue() { return 1; }
            @Override public void destroy() { }
        };
    }
}
