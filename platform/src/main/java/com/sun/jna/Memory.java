package com.sun.jna;

/** Minimal browser stand-in for com.sun.jna.Memory. */
public class Memory extends Pointer {
    public Memory(long size) {
        super(0L);
    }
}
