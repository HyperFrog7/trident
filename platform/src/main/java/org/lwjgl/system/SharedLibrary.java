package org.lwjgl.system;

/** Browser-side stand-in for LWJGL's loaded native library handle. */
public interface SharedLibrary {
    default void free() {
    }
}
