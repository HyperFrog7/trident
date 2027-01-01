package com.sun.jna;

/** Minimal browser stand-in for com.sun.jna.Native. */
public final class Native {
    private Native() {
    }

    public static int getLastError() { return 0; }
    public static void setLastError(int err) { }
    public static void load(String libraryName, Class<?> interfaceClass) { }
    public static String getLibraryPath(Object library) { return ""; }
    public static long getDirectBufferAddress(java.nio.Buffer buf) { return 0L; }
}
