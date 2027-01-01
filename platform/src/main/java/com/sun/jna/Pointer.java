package com.sun.jna;

/** Minimal browser stand-in for com.sun.jna.Pointer. */
public class Pointer {
    public static final Pointer NULL = new Pointer(0L);
    protected final long peer;

    public Pointer(long peer) {
        this.peer = peer;
    }

    public long peer() {
        return peer;
    }

    public int[] getIntArray(long offset, int length) { return new int[0]; }
    public byte[] getByteArray(long offset, int length) { return new byte[0]; }
    public String getString(long offset) { return ""; }
    public String getWideString(long offset) { return ""; }
    public void setInt(long offset, int value) { }
    public void setLong(long offset, long value) { }
    public int getInt(long offset) { return 0; }
    public long getLong(long offset) { return 0L; }
    public Pointer share(long offset) { return this; }
    public Pointer getPointer(long offset) { return NULL; }
}
