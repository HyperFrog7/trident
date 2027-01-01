package com.mojang.blaze3d.platform;

/** Browser shadow: native LWJGL allocator tracking does not exist in the web build. */
public class DebugMemoryUntracker {
    public static void untrack(final long address) {
    }
}
