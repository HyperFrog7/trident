package org.teavm.classlib.java.nio.file.attribute;

import java.io.IOException;

/** Browser classlib mapping for java.nio.file.attribute.BasicFileAttributeView. */
public interface TBasicFileAttributeView extends TFileAttributeView {
    java.nio.file.attribute.BasicFileAttributes readAttributes() throws IOException;

    void setTimes(java.nio.file.attribute.FileTime lastModifiedTime,
            java.nio.file.attribute.FileTime lastAccessTime,
            java.nio.file.attribute.FileTime createTime) throws IOException;
}
