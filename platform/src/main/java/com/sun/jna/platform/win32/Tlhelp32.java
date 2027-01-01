package com.sun.jna.platform.win32;

/** Minimal browser stand-in for com.sun.jna.platform.win32.Tlhelp32. */
public final class Tlhelp32 {
    private Tlhelp32() {
    }

    public static final class MODULEENTRY32W {
        public String szModule() { return ""; }
        public String szExePath() { return ""; }
    }
}
