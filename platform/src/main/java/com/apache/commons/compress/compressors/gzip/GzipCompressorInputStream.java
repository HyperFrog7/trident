package com.apache.commons.compress.compressors.gzip;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.zip.GZIPInputStream;

/** Browser-side stand-in for Commons Compress gzip input. */
public class GzipCompressorInputStream extends InputStream {
    private final FilterInputStream delegate;

    public GzipCompressorInputStream(final InputStream input) throws IOException {
        this.delegate = new FilterInputStream(new GZIPInputStream(input)) {
        };
    }

    public GzipCompressorInputStream(final InputStream input, final boolean decompressConcatenated) throws IOException {
        this(input);
    }

    @Override
    public int read() throws IOException {
        return delegate.read();
    }

    @Override
    public int read(final byte[] buffer, final int offset, final int length) throws IOException {
        return delegate.read(buffer, offset, length);
    }

    @Override
    public int available() throws IOException {
        return delegate.available();
    }

    @Override
    public void close() throws IOException {
        delegate.close();
    }
}
