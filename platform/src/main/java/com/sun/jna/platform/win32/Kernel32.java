package com.sun.jna.platform.win32;

/** Minimal browser stand-in for com.sun.jna.platform.win32.Kernel32. */
public interface Kernel32 {
    Kernel32 INSTANCE = new Kernel32() {
        @Override public int GetCurrentProcessId() { return 0; }
        @Override public int GetLastError() { return 0; }
        @Override public int GetCurrentThreadId() { return 0; }
    };

    int GetCurrentProcessId();
    int GetLastError();
    int GetCurrentThreadId();
}
