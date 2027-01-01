package org.lwjgl.openal;

/** Browser-side stand-in for ALC_SOFT_system_events. */
public class SOFTSystemEvents {
    protected SOFTSystemEvents() {
    }

    public static int alcEventIsSupportedSOFT(final int eventType, final int deviceType) {
        return 0;
    }

    public static boolean alcEventControlSOFT(final int[] eventTypes, final boolean enable) {
        return true;
    }

    public static boolean alcEventCallbackSOFT(final SOFTSystemEventProcI callback, final long userParam) {
        return true;
    }
}
