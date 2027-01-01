package com.sun.jna;

/** Minimal browser stand-in for com.sun.jna.Platform. */
public final class Platform {
    private Platform() {
    }

    public static boolean isWindows() { return false; }
    public static boolean isMac() { return false; }
    public static boolean isLinux() { return true; }
    public static boolean isFreeBSD() { return false; }
    public static boolean isOpenBSD() { return false; }
    public static boolean isSolaris() { return false; }
    public static boolean isAIX() { return false; }
    public static boolean isAndroid() { return false; }
    public static boolean is64Bit() { return true; }
    public static boolean isARM() { return false; }
    public static boolean isIntel() { return true; }
    public static String RESOURCE_PREFIX = "platform";
}
