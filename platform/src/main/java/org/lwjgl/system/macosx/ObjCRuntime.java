package org.lwjgl.system.macosx;

/** Browser stand-in: macOS Objective-C runtime is not present. */
public final class ObjCRuntime {
    private ObjCRuntime() {
    }

    public static boolean isMacOSX() {
        return false;
    }
}
