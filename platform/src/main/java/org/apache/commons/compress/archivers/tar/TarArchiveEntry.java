package org.apache.commons.compress.archivers.tar;

import java.io.File;

/** Minimal browser stand-in for org.apache.commons.compress.archivers.tar.TarArchiveEntry. */
public class TarArchiveEntry {
    private final String name;
    private final boolean directory;
    private long size;

    public TarArchiveEntry(File file, String fileName) {
        this.name = fileName;
        this.directory = file != null && file.isDirectory();
    }

    public String getName() { return name; }
    public boolean isDirectory() { return directory; }
    public long getSize() { return size; }
    public void setSize(long size) { this.size = size; }
    public void setMode(int mode) { }
    public boolean isFile() { return !directory; }
    public byte[] getLinkFlag() { return new byte[] { '0' }; }
}
