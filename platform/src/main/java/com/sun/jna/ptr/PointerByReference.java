package com.sun.jna.ptr;

import com.sun.jna.Pointer;

/** Minimal browser stand-in for com.sun.jna.ptr.PointerByReference. */
public class PointerByReference extends ByReference {
    private Pointer value = Pointer.NULL;

    public PointerByReference() {
        super(8);
    }

    public Pointer getValue() { return value; }
    public void setValue(Pointer value) { this.value = value; }
}
