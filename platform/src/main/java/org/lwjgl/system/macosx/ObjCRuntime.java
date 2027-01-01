package org.lwjgl.system.macosx;

/** Browser stand-in: macOS Objective-C runtime is not present. */
public final class ObjCRuntime {
    private ObjCRuntime() {
    }

    public static boolean isMacOSX() {
        return false;
    }

    public static long sel_getUid(CharSequence name) {
        return 0L;
    }

    public static long sel_getUid(String name) {
        return 0L;
    }
}
