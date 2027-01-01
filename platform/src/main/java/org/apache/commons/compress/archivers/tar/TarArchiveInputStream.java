package org.apache.commons.compress.archivers.tar;

import java.io.IOException;
import java.io.InputStream;

/** Minimal browser stand-in for org.apache.commons.compress.archivers.tar.TarArchiveInputStream. */
public class TarArchiveInputStream extends InputStream {
    private final InputStream input;

    public TarArchiveInputStream(InputStream input) {
        this.input = input;
    }

    public TarArchiveEntry getNextTarEntry() throws IOException {
        return null;
    }

    public TarArchiveEntry getNextEntry() throws IOException {
        return getNextTarEntry();
    }

    @Override public int read() throws IOException { return input.read(); }
    @Override public int read(byte[] b, int off, int len) throws IOException { return input.read(b, off, len); }
    @Override public void close() throws IOException { input.close(); }
}
