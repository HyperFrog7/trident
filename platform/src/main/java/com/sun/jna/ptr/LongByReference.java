package com.sun.jna.ptr;

/** Minimal browser stand-in for com.sun.jna.ptr.LongByReference. */
public class LongByReference extends ByReference {
    private long value;

    public LongByReference() {
        super(8);
    }

    public LongByReference(long value) {
        super(8);
        this.value = value;
    }

    public long getValue() { return value; }
    public void setValue(long value) { this.value = value; }
}
