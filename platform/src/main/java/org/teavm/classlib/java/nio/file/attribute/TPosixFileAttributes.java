package org.teavm.classlib.java.nio.file.attribute;

import java.util.Set;

/** Browser classlib mapping for java.nio.file.attribute.PosixFileAttributes. */
public interface TPosixFileAttributes extends java.nio.file.attribute.BasicFileAttributes {
    Object owner();
    Object group();
    Set<java.nio.file.attribute.PosixFilePermission> permissions();
}
