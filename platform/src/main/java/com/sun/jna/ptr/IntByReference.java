package com.sun.jna.ptr;

/** Minimal browser stand-in for com.sun.jna.ptr.IntByReference. */
public class IntByReference extends ByReference {
    private int value;

    public IntByReference() {
        super(4);
    }

    public IntByReference(int value) {
        super(4);
        this.value = value;
    }

    public int getValue() { return value; }
    public void setValue(int value) { this.value = value; }
}
