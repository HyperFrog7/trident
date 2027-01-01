package com.sun.jna.platform.win32;

import com.sun.jna.platform.win32.Tlhelp32.MODULEENTRY32W;
import java.util.Collections;
import java.util.List;

/** Minimal browser stand-in for com.sun.jna.platform.win32.Kernel32Util. */
public final class Kernel32Util {
    private Kernel32Util() {
    }

    public static List<MODULEENTRY32W> getModules(int processId) {
        return Collections.emptyList();
    }
}
