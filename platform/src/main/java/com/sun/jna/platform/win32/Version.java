package com.sun.jna.platform.win32;

import com.sun.jna.Pointer;
import com.sun.jna.ptr.IntByReference;
import com.sun.jna.ptr.PointerByReference;

/** Minimal browser stand-in for com.sun.jna.platform.win32.Version. */
public interface Version {
    Version INSTANCE = new Version() {
        @Override public int GetFileVersionInfoSize(String fileName, IntByReference handle) { return 0; }
        @Override public boolean GetFileVersionInfo(String fileName, int handle, int length, Pointer data) {
            return false;
        }
        @Override public boolean VerQueryValue(Pointer block, String subBlock, PointerByReference buffer, IntByReference length) {
            return false;
        }
    };

    int GetFileVersionInfoSize(String fileName, IntByReference handle);
    boolean GetFileVersionInfo(String fileName, int handle, int length, Pointer data);
    boolean VerQueryValue(Pointer block, String subBlock, PointerByReference buffer, IntByReference length);
}
