package com.sun.jna.ptr;

/** Minimal browser stand-in for com.sun.jna.ptr.ByReference. */
public abstract class ByReference {
    protected long pointer;

    protected ByReference(int dataSize) {
        this.pointer = 0L;
    }
}
