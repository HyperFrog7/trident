package org.lwjgl;

/** Browser-side stand-in for LWJGL's version report. */
public final class Version {
    private Version() {
    }

    public static String getVersion() {
        return "3.4.3-mojang (trident web)";
    }

    public static String getVersionLine() {
        return "LWJGL " + getVersion();
    }
}
