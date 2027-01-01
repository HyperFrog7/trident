package org.teavm.classlib.java.nio.file.attribute;

import java.io.IOException;

/** Browser classlib mapping for java.nio.file.attribute.DosFileAttributeView. */
public interface TDosFileAttributeView extends TBasicFileAttributeView {
    boolean isReadOnly();
    boolean isHidden();
    boolean isArchive();
    boolean isSystem();
    void setReadOnly(boolean value) throws IOException;
    void setHidden(boolean value) throws IOException;
    void setArchive(boolean value) throws IOException;
    void setSystem(boolean value) throws IOException;
}
