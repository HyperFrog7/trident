package org.teavm.classlib.java.io;

import java.io.IOException;

/** Browser classlib mapping for java.io.FileDescriptor; descriptor sync is unavailable. */
public final class TFileDescriptor {
    public static final TFileDescriptor in = new TFileDescriptor();
    public static final TFileDescriptor out = new TFileDescriptor();
    public static final TFileDescriptor err = new TFileDescriptor();

    private boolean valid = true;

    public TFileDescriptor() {
    }

    public boolean valid() {
        return valid;
    }

    public void sync() throws IOException {
    }
}
