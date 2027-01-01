package org.lwjgl.openal;

/** Browser-side stand-in for the ALC_SOFT_system_events callback. */
public interface SOFTSystemEventProcI {
    void invoke(int eventType, int deviceType, long device, int messageLength, long messagePtr, long userParam);
}
