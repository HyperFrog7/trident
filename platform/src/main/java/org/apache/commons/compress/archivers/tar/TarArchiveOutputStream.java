package org.apache.commons.compress.archivers.tar;

import java.io.IOException;
import java.io.OutputStream;

/** Minimal browser stand-in for org.apache.commons.compress.archivers.tar.TarArchiveOutputStream. */
public class TarArchiveOutputStream extends OutputStream {
    public static final int LONG_FILE_MODE_POSIX = 1;
    public static final int LONG_FILE_MODE_GNU = 2;
    public static final int LONG_FILE_MODE_ERROR = 0;

    private final OutputStream output;
    private long bytesWritten;

    public TarArchiveOutputStream(OutputStream output) {
        this.output = output;
    }

    public void putArchiveEntry(TarArchiveEntry entry) throws IOException {
    }

    public void closeArchiveEntry() throws IOException {
    }

    public void finish() throws IOException {
        output.flush();
    }

    public long getBytesWritten() { return bytesWritten; }

    public void setLongFileMode(int mode) {
    }

    public void setBigNumberMode(int mode) {
    }

    @Override public void write(int b) throws IOException {
        output.write(b);
        bytesWritten++;
    }

    @Override public void write(byte[] b, int off, int len) throws IOException {
        output.write(b, off, len);
        bytesWritten += len;
    }

    @Override public void flush() throws IOException { output.flush(); }

    @Override public void close() throws IOException {
        finish();
        output.close();
    }
}
